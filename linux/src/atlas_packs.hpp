#pragma once

#include <QByteArray>
#include <QString>
#include <QVector>

namespace lectura {
/** Pack publié de l’Atlas : un domaine, une version, un ZIP vérifié par taille et SHA-256. */
struct AtlasPack {
    QString domainId, slug, title, version, url, sha256;
    qint64 size = 0;
    int count = 0;
};

/** Adresse de l’index publié, et préfixe obligatoire des ZIP. Seule la recette les change (LECTURA_TEST_ATLAS_*). */
QString atlasIndexUrl();
QString atlasPackPrefix();
/** Lit l’index publié (schéma 1). Une seule entrée invalide refuse tout l’index, comme HoloAtlas.parseIndex sur Android. */
bool parseAtlasPacks(const QByteArray &bytes, QVector<AtlasPack> *packs, QString *error);
/** Compare deux versions « 0.7.2 » nombre par nombre : négatif, nul ou positif. */
int compareAtlasVersions(const QString &a, const QString &b);
/** Dossier d’un domaine sous la racine de l’Atlas. */
QString atlasDomainDir(const QString &root, const QString &domainId);
/** Version installée d’un domaine (un seul ZIP est gardé), ou vide. */
QString installedAtlasVersion(const QString &root, const QString &domainId);
/** Vérifie taille et SHA-256 du fichier, puis le met à la place de l’ancienne version. Un fichier refusé est supprimé. */
bool installAtlasPack(const QString &root, const AtlasPack &pack, const QString &zip, QString *error);
/** Index installé, à côté des domaines : base de l’empreinte (règle slug/nom + packs-index.json). */
QString atlasInstalledIndexPath(const QString &root);
/** Écrit l’index sur lequel repose l’installation courante. Écriture atomique. */
bool saveAtlasIndex(const QString &root, const QByteArray &bytes);

/** Que faire de la réponse HTTP d’une reprise : ajouter la suite, repartir de zéro, déjà complet ou échec. */
enum class ResumeAction { Append, Replace, Complete, Fail };
ResumeAction resumeAction(int status, qint64 have, qint64 size, const QString &contentRange);
}
