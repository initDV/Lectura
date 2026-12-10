import unittest
from fractions import Fraction
from mesurer import mesurer_cadence


class CadenceTest(unittest.TestCase):
    def test_trente(self):
        r = mesurer_cadence([i * 1000 for i in range(601)], Fraction(1, 30000))
        self.assertEqual(r['objectif_30'], 'objectif_tenu')
        self.assertEqual(r['images_par_seconde_pts'], 30)
        self.assertEqual(r['fenetre_pts_s'], 20)

    def test_quinze(self):
        r = mesurer_cadence([i * 2000 for i in range(301)], Fraction(1, 30000))
        self.assertEqual(r['images_par_seconde_pts'], 15)
        self.assertEqual(r['objectif_30'], 'objectif_non_tenu')

    def test_moyenne_proche_mais_trou(self):
        pts = [i * 1000 for i in range(601) if i not in (301, 302, 303)]
        r = mesurer_cadence(pts, Fraction(1, 30000))
        self.assertGreater(r['images_par_seconde_pts'], 29)
        self.assertGreater(r['delai_max_ms'], 130)
        self.assertEqual(r['objectif_30'], 'objectif_non_tenu')

    def test_prise_trop_courte(self):
        r = mesurer_cadence([i * 1000 for i in range(91)], Fraction(1, 30000))
        self.assertEqual(r['images_par_seconde_pts'], 30)
        self.assertEqual(r['objectif_30'], 'prise_trop_courte')

    def test_pts_invalides(self):
        for pts in ([], [0], [0, 0], [0, 2, 1]):
            with self.subTest(pts=pts), self.assertRaises(ValueError):
                mesurer_cadence(pts, Fraction(1, 30000))
