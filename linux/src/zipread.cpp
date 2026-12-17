#include "zipread.hpp"

#include <QFile>

#include <zlib.h>

namespace lectura::zip {
namespace {

constexpr quint32 kEndOfCentral = 0x06054b50, kCentral = 0x02014b50, kLocal = 0x04034b50;
constexpr qsizetype kEndSize = 22, kEndSearch = 65535 + kEndSize;

quint8 byteAt(const QByteArray &d, qsizetype p) { return static_cast<quint8>(d.at(p)); }
quint16 u16(const QByteArray &d, qsizetype p) { return quint16(byteAt(d, p) | (byteAt(d, p + 1) << 8)); }
quint32 u32(const QByteArray &d, qsizetype p) {
    return quint32(byteAt(d, p)) | (quint32(byteAt(d, p + 1)) << 8) | (quint32(byteAt(d, p + 2)) << 16)
           | (quint32(byteAt(d, p + 3)) << 24);
}

// Décompression deflate brute (sans en-tête zlib), taille exacte attendue.
bool inflateRaw(const QByteArray &in, qsizetype expected, QByteArray *out) {
    out->clear();
    if (expected == 0) return true;
    z_stream s{};
    if (inflateInit2(&s, -MAX_WBITS) != Z_OK) return false;
    out->resize(expected);
    s.next_in = reinterpret_cast<Bytef *>(const_cast<char *>(in.constData()));
    s.avail_in = uInt(in.size());
    s.next_out = reinterpret_cast<Bytef *>(out->data());
    s.avail_out = uInt(expected);
    const int rc = inflate(&s, Z_FINISH);
    const bool done = rc == Z_STREAM_END && qsizetype(s.total_out) == expected;
    inflateEnd(&s);
    return done;
}

}  // namespace

Archive::Archive(const QString &file) {
    QFile handle(file);
    if (!handle.open(QIODevice::ReadOnly)) return;
    data = handle.readAll();
    const qsizetype n = data.size();
    if (n < kEndSize) return;
    qsizetype end = -1;
    for (qsizetype p = n - kEndSize; p >= 0 && p >= n - kEndSearch; --p)
        if (u32(data, p) == kEndOfCentral) {
            end = p;
            break;
        }
    if (end < 0) return;
    const quint16 count = u16(data, end + 10);
    qsizetype pos = qsizetype(u32(data, end + 16));
    for (quint16 i = 0; i < count; ++i) {
        if (pos < 0 || pos + 46 > n || u32(data, pos) != kCentral) return;
        Item item;
        item.method = u16(data, pos + 10);
        item.compressed = u32(data, pos + 20);
        item.size = u32(data, pos + 24);
        const quint16 nameLength = u16(data, pos + 28), extraLength = u16(data, pos + 30),
                      commentLength = u16(data, pos + 32);
        item.local = u32(data, pos + 42);
        if (pos + 46 + nameLength > n) return;
        item.name = QString::fromUtf8(data.constData() + pos + 46, nameLength);
        items.push_back(item);
        pos += 46 + qsizetype(nameLength) + extraLength + commentLength;
    }
    valid = true;
}

QStringList Archive::names() const {
    QStringList out;
    for (const Item &item : items) out << item.name;
    return out;
}

QByteArray Archive::entry(const QString &name, qint64 maxBytes) const {
    for (const Item &item : items) {
        if (item.name != name) continue;
        if (qint64(item.size) > maxBytes) return {};
        const qsizetype local = qsizetype(item.local), n = data.size();
        if (local + 30 > n || u32(data, local) != kLocal) return {};
        const qsizetype start = local + 30 + u16(data, local + 26) + u16(data, local + 28);
        if (start + qsizetype(item.compressed) > n) return {};
        const QByteArray raw = data.mid(start, qsizetype(item.compressed));
        QByteArray bytes;
        if (item.method == 0) bytes = raw;
        else if (item.method == 8) {
            if (!inflateRaw(raw, qsizetype(item.size), &bytes)) return {};
        } else return {};
        return bytes.size() == qsizetype(item.size) ? bytes : QByteArray();
    }
    return {};
}

}  // namespace lectura::zip
