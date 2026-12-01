"""Prépare les manifestes de la recette sans modifier ceux de distribution."""
import sys
from pathlib import Path
from xml.etree import ElementTree as ET

NS = 'http://schemas.android.com/apk/res/android'
A = '{' + NS + '}'
APP = 'io.github.initdv.lectura'
QA = APP + '.videoqa'
ET.register_namespace('android', NS)


def variant(source, target, tests=False):
    tree = ET.parse(source)
    root = tree.getroot()
    old = APP + ('.tests' if tests else '')
    new = QA + ('.tests' if tests else '')
    if root.get('package') != old:
        raise ValueError(f'Paquet inattendu dans {source}')
    root.set('package', new)
    root.find('application').set(A + 'label', 'Tests Lectura vidéo' if tests else 'Lectura · Essai vidéo')
    for element in root.iter():
        # Le package du manifeste change, pas celui des classes Java.
        name = element.get(A + 'name', '')
        if name.startswith('.'):
            element.set(A + 'name', old + name)
    if tests:
        for runner in root.findall('instrumentation'):
            if runner.get(A + 'targetPackage') != APP:
                raise ValueError(f'Cible inattendue dans {source}')
            runner.set(A + 'targetPackage', QA)
    else:
        provider = root.find('application/provider')
        if provider is None or provider.get(A + 'authorities') != APP + '.files':
            raise ValueError(f'Autorité de partage inattendue dans {source}')
        provider.set(A + 'authorities', QA + '.files')
    tree.write(target, encoding='utf-8', xml_declaration=True)


if __name__ == '__main__':
    output = Path(sys.argv[1])
    variant('android/AndroidManifest.xml', output / 'video-qa.xml')
    variant('android/tests/AndroidManifest.xml', output / 'video-qa-tests.xml', tests=True)
