"""Prépare les manifestes d’une variante de test sans modifier ceux de distribution.

Usage : manifeste.py SORTIE [videoqa|cerveau]. Chaque variante a son paquet, donc s’installe à côté de Lectura.
"""
import sys
from pathlib import Path
from xml.etree import ElementTree as ET

NS = 'http://schemas.android.com/apk/res/android'
A = '{' + NS + '}'
APP = 'io.github.initdv.lectura'
# suffixe du paquet -> (libellé de l’application, libellé de l’instrumentation)
VARIANTES = {
    'videoqa': ('Lectura · Essai vidéo', 'Tests Lectura vidéo'),
    'cerveau': ('Lectura · Cerveau essai', 'Tests Lectura Cerveau'),
}
ET.register_namespace('android', NS)


def variant(source, target, qa, label, tests=False):
    tree = ET.parse(source)
    root = tree.getroot()
    old = APP + ('.tests' if tests else '')
    new = qa + ('.tests' if tests else '')
    if root.get('package') != old:
        raise ValueError(f'Paquet inattendu dans {source}')
    root.set('package', new)
    root.find('application').set(A + 'label', label)
    for element in root.iter():
        # Le package du manifeste change, pas celui des classes Java.
        name = element.get(A + 'name', '')
        if name.startswith('.'):
            element.set(A + 'name', old + name)
    if tests:
        for runner in root.findall('instrumentation'):
            if runner.get(A + 'targetPackage') != APP:
                raise ValueError(f'Cible inattendue dans {source}')
            runner.set(A + 'targetPackage', qa)
    else:
        provider = root.find('application/provider')
        if provider is None or provider.get(A + 'authorities') != APP + '.files':
            raise ValueError(f'Autorité de partage inattendue dans {source}')
        provider.set(A + 'authorities', qa + '.files')
    tree.write(target, encoding='utf-8', xml_declaration=True)


if __name__ == '__main__':
    output = Path(sys.argv[1])
    suffixe = sys.argv[2] if len(sys.argv) > 2 else 'videoqa'
    if suffixe not in VARIANTES:
        raise SystemExit(f'Variante inconnue : {suffixe}')
    label, label_tests = VARIANTES[suffixe]
    qa = APP + '.' + suffixe
    variant('android/AndroidManifest.xml', output / 'video-qa.xml', qa, label)
    variant('android/tests/AndroidManifest.xml', output / 'video-qa-tests.xml', qa, label_tests, tests=True)
