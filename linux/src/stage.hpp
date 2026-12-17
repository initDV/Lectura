#pragma once

#include "holo_show.hpp"
#include "model.hpp"

#include <QColor>
#include <QImage>
#include <QRectF>
#include <QWidget>
#include <QSize>
#include <memory>

namespace lectura {
struct Art {
    QString id, name;
    QJsonObject definition;
    QByteArray tree;
    QImage icon;
    QRectF view;
    bool human() const { return definition.value("rig").toString() == "aicha"; }
};
QVector<Art> catalogue(const QString &directory);
QImage rasterize(const QByteArray &svg, const QSize &size);

struct Frame {
    QByteArray svg;
    double advance = 0;
    int chars = 0;
};

class Script;
class Motion {
public:
    explicit Motion(const QString &assets);
    ~Motion();
    Motion(const Motion &) = delete;
    Motion &operator=(const Motion &) = delete;
    void configure(const Art &art, const QJsonObject &track);
    Frame frame(double ms, double level = 0, bool reduced = false, double idle = 0);
    QJsonObject corridor(double bottom, double advance);
private:
    std::unique_ptr<Script> engine;
};

// Pixel painter shared by the live QWidget and the video encoder. No widgets or wall clock.
class SceneCanvas {
public:
    explicit SceneCanvas(const QString &assets) : motion(assets) {}
    void configure(const Art &art, const QJsonObject &track);
    /** Image suivante. art : hologramme affiché à localMs dans sa fenêtre (null : aucun). Sans effet hors mode Atlas. */
    bool frame(double ms, double level, bool reduced, double idle = 0,
               const std::shared_ptr<const holo::HologramArt> &art = {}, double localMs = 0);
    /** Mode Atlas (Oui) : la scène se partage en deux, personnage à gauche, hologramme à droite. */
    void setAtlas(bool on);
    int visibleChars() const { return current.chars; }
    void paint(QPainter &painter, const QSizeF &surface, qreal dpr = 1);
    /** Cadre du personnage dans la surface (taille, zoom et décalage du projet appliqués). */
    QRectF viewport(const QSizeF &surface) const;
private:
    void decor(QPainter &p, const QSizeF &surface, const QRectF &target);
    void hologram(QPainter &p, const QRectF &zone, qreal dpr);
    Motion motion;
    bool atlas = false;
    std::shared_ptr<const holo::HologramArt> holoArt;
    QByteArray holoBytes;
    QImage holoImage;
    QSize holoPixels;
    QImage portrait;
    QRectF view;
    bool human = false;
    Frame current;
    QSize pixels;
    double projectedBottom = 0, projectedAdvance = 0;
    QJsonObject tiles;
    // Décor (mur, sol, horizon, néon) et taille du personnage en %, lus dans la configuration.
    QColor mur, sol, horizon, neon;
    // Fond du projet (reglages.fond) ; fond uni : le décor n’est pas dessiné (reglages.fondUni, D32).
    QColor fond{"#0d0d12"};
    bool solid = false;
    // Cadrage du projet : taille (échelle), zoom et décalage en fractions, lus dans la configuration.
    double scale = 1, zoom = 1, offsetX = 0, offsetY = 0;
};

class Stage final : public QWidget {
public:
    explicit Stage(const QString &assets, QWidget *parent = nullptr);
    void configure(const Art &art, const QJsonObject &track);
    int frame(double ms, double level, bool reduced, double idle,
              const std::shared_ptr<const holo::HologramArt> &art = {}, double localMs = 0);
    void setAtlas(bool on);
protected:
    void paintEvent(QPaintEvent *) override;
private:
    SceneCanvas canvas;
};
}
