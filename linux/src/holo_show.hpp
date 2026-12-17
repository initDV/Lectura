#pragma once

// Affichage des hologrammes sur la scène (PC). Pur calcul, sans widget :
// - timeline : fenêtres d’apparition calées sur les répliques (port de HoloPlan.fromPlacements, Android) ;
// - placementRect : cadre de l’hologramme dans la zone libre (port de HoloPlacement.rect) ;
// - HologramArt : animations CSS du SVG (port de HoloMotion), appliquées par réécriture XML avant le rendu.

#include "holo_plan.hpp"
#include "model.hpp"

#include <QByteArray>
#include <QRectF>

#include <memory>
#include <set>
#include <vector>

namespace lectura::holo {

/** Dessin d’un hologramme : SVG source et animations lues une fois. */
class HologramArt {
public:
    explicit HologramArt(QByteArray svg);
    /** Vrai si le SVG a pu être lu (sinon il est affiché tel quel, sans animation). */
    bool ok() const { return valid; }
    /** SVG à {@code ms} millisecondes depuis le début de l’hologramme. reduce : sans animation (réglage Réduire). */
    QByteArray at(double ms, bool reduce) const;
    const QByteArray &source() const { return svg; }

    struct Motion;

private:
    QByteArray svg;
    std::shared_ptr<const Motion> motion;
    bool valid = false;
};

/** Une fenêtre d’apparition : hologramme, intervalle en millisecondes de la piste, dessin. */
struct Show {
    QString id, title;
    double from = 0, to = 0;
    std::shared_ptr<const HologramArt> art;
};

/**
 * Fenêtres d’apparition des placements dont le début tombe dans une réplique parlée. Les placements sans hologramme
 * installé sont ignorés ; un même hologramme ne réapparaît pas avant minDelayMs ; une fenêtre dure au moins 2,5 s
 * et s’arrête au début de la suivante. Les dessins (art) restent vides : le contrôleur les charge.
 */
std::vector<Show> timeline(const std::vector<Placement> &placements, const QVector<Cue> &cues,
                           const std::set<QString> &installed, double minDelayMs);

/** Cadre {x, y, w, h} d’un hologramme dans la zone : 96 % de la zone à 100 %, décalages en pourcentage (±50). */
QRectF placementRect(const QRectF &zone, double taille, double x, double y);

}  // namespace lectura::holo
