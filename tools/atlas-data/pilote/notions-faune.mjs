import { sujet, planche, rect, ovale, disque, forme, fleche, texte, trait } from './dessin.mjs';

const serie = (sous, rubrique, lignes) => lignes.map(args => sujet('Animalier', sous, rubrique, ...args));
const vert = '#1b705e', brun = '#944b2d', bleu = '#345c83', encre = '#163e33', pale = '#dce9dd';
const leg = (x,y,m,c = encre) => texte(x,y,m,c,14,'middle');
const rond = (x,y,r,c) => disque(x,y,r,c,vert);
const special = (id, nom, sous, rubrique, description, expressions, dessiner, scenario, pied) => {
  const fiche = { id: `animal-${id}`, nom, classement: ['Animalier', sous, rubrique], description,
    expressions: expressions.split('|'), rappels: [] };
  return { ...fiche, svg:planche(fiche,dessiner(),pied), scenario:scenario.map(([mots,zone,trajet = null]) => ({ mots, zone, trajet, suite:'' })) };
};

export const anatomie = [
  special('oeuf-oiseau','Coupe d’un œuf d’oiseau','Anatomie et cycles','Développement',
    'La coquille poreuse protège le contenu. Un embryon se développe sur le jaune dans un œuf fécondé. La chambre à air est située vers le gros bout.',
    'coupe d’un œuf d’oiseau|chambre à air de l’œuf|anatomie d’un œuf d’oiseau|bird egg cross section', () =>
      forme('M63 151q-11-33 34-56 77-44 134-8 47 34 21 82-23 45-76 39-81-12-113-57z','#e4cca1',brun,2.8)+
      forme('M73 147q-10-26 32-48 67-36 121-3 36 27 16 69-20 35-65 31-70-10-104-49z','#fbf7e5',brun,1.3)+
      forme('M222 95Q271 125 237 177q-19-20-15-82z','#c6e2d9',vert,1.4)+
      rond(166,141,26,'#edb855')+ovale(164,113,9,4,'#b66849')+
      trait([[114,96],[285,82],[297,82]],brun)+trait([[238,127],[292,127]],vert)+
      trait([[183,154],[271,180],[296,180]],brun)+leg(344,87,'Coquille')+leg(344,132,'Chambre à air')+leg(344,185,'Jaune'),
    [['coquille|coquille poreuse',[76,74,151,42]],['chambre à air',[217,95,52,85]],['jaune',[134,113,63,57]]], 'Coupe simplifiée (gros bout à droite)'),
  ...serie('Anatomie et cycles','Développement',[
    ['mue-serpent','Mue d’un serpent','La nouvelle couche externe se forme sous l’ancienne. Le serpent se frotte pour s’en dégager ; l’exuvie peut se détacher d’un seul tenant.', 'mue d’un serpent|mue des serpents|mue du serpent|snake shedding','flux',
      'serpent|Serpent;paroi|Ancienne peau;feuille|Exuvie','La vieille peau est parfois retrouvée entière'],
    ['metamorphose-grenouille','Métamorphose de la grenouille','Le têtard se développe dans l’eau. Chez de nombreuses grenouilles, les pattes apparaissent et la queue régresse quand la forme adulte se met en place.', 'métamorphose de la grenouille|métamorphose du têtard|frog metamorphosis','boucle',
      'oeuf|Œufs;poisson|Têtard;patte|Pattes;grenouille|Adulte','Les étapes sont schématiques et peuvent varier'],
    ['metamorphose-papillon','Métamorphose du papillon','L’œuf donne une larve, la chenille. Une chrysalide suit, puis le papillon adulte émerge.', 'métamorphose du papillon|cycle de vie d’un papillon|cycle de vie du papillon|butterfly life cycle','boucle',
      'oeuf|Œuf;serpent|Chenille;graine|Chrysalide;insecte|Papillon','La chrysalide est une étape, pas une simple cachette'],
    ['jeune-marsupial','Développement du jeune marsupial','Le jeune naît à un stade précoce et poursuit une grande partie de son développement attaché à une mamelle. Une poche existe chez de nombreuses espèces mais pas toutes.', 'développement du jeune marsupial|jeune marsupial à la naissance|développement marsupial|marsupial development','flux',
      'vie|Naissance;graine|Mamelle;patte|Jeune','La poche n’est pas présente chez tous les marsupiaux'],
  ]),
  special('branchies-poisson','Branchies d’un poisson','Anatomie et cycles','Respiration',
    'L’eau passe entre les lamelles. L’oxygène dissous peut diffuser vers le sang, et le dioxyde de carbone dans l’autre sens.',
    'branchies d’un poisson|branchies du poisson|branchies des poissons|respiration branchiale du poisson|fish gills', () =>
      rect(32,84,356,115,'#f2f7eb',10,vert)+
      Array.from({length:6},(_,i)=>{
        const x=62+i*47;
        return forme(`M${x} 113q-13 23 0 53l15 0q-13-30 0-53z`,'#e6b6a8',brun,1.6)+
          fleche([x+25,171],[x+25,113],bleu,1.7)+fleche([x+23,143],[x+11,143],vert,1.5);
      }).join('')+
      leg(128,102,'Sang dans les lamelles',brun)+leg(301,190,'Eau entre les lamelles',bleu),
    [['lamelles|sang',[54,103,290,63]],['oxygène|diffuse',[71,129,282,34]],['courant d’eau|eau',[106,152,275,47]]], 'L’oxygène traverse la paroi ; l’eau ne se mêle pas au sang'),
  ...serie('Anatomie et cycles','Respiration',[
    ['respiration-cetaces','Respiration des cétacés','Les cétacés utilisent des poumons. Un ou deux évents sur le dessus de la tête leur permettent de respirer à la surface, selon le groupe.', 'respiration des cétacés|évent respiratoire des cétacés|respiration des baleines|cetacean breathing','etages',
      'eau|Surface de l’eau;onde|Évent;vie|Poumons','Contrairement aux branchies, les poumons utilisent l’air'],
  ]),
  special('structure-plume','Structure d’une plume de vol','Anatomie et cycles','Soutien et mouvement',
    'Le rachis forme l’axe de la plume. Des barbes se ramifient de chaque côté ; leurs barbules contribuent à former une surface cohérente.',
    'structure d’une plume de vol|rachis d’une plume|barbes d’une plume|flight feather structure', () => {
      const bord=forme('M64 192q-27-70 25-94 44-23 148-12-36 70-96 94-31 12-77 12z','#c6dec9',vert,2.2);
      const barbes=Array.from({length:9},(_,i)=>{
        const x=76+16*i,y=180-9.4*i;
        return trait([[x-11,y-23],[x,y],[x+24,y+5]],vert,1.2);
      }).join('');
      return bord+barbes+trait([[45,207],[78,181],[219,98]],brun,3)+
        fleche([292,103],[151,136],brun)+fleche([294,142],[176,151],vert)+
        fleche([296,181],[148,158],bleu)+leg(344,106,'Rachis',brun)+leg(342,146,'Barbes',vert)+leg(344,186,'Barbules',bleu)+
        trait([[118,149],[126,158],[134,147],[142,156],[150,145],[158,154]],bleu,1.6);
    }, [['rachis|axe',[56,85,178,127]],['barbes',[81,103,130,72]],['barbules',[113,135,70,39]]], 'Le détail des barbules est agrandi schématiquement'),
  ...serie('Anatomie et cycles','Soutien et mouvement',[
    ['exosquelette','Exosquelette d’un arthropode','La cuticule soutient et protège le corps. L’animal doit muer pour agrandir cette enveloppe externe peu extensible.', 'exosquelette d’un arthropode|exosquelette des arthropodes|exosquelette d’un insecte|arthropod exoskeleton','flux',
      'insecte|Corps;paroi|Cuticule;cycle|Mue','Le squelette est à l’extérieur'],
    ['ecailles-poisson','Écailles d’un poisson','Chez beaucoup de poissons osseux, des écailles se recouvrent partiellement. Le motif explique la disposition, pas l’aspect de toutes les espèces.', 'écailles d’un poisson|écailles des poissons|fish scales','etages',
      'poisson|Surface du corps;miroir|Écailles imbriquées;eau|En contact avec l’eau','Il existe plusieurs types d’écailles'],
    ['pattes-palmees','Pattes palmées','La peau tendue entre certains doigts augmente la surface qui pousse l’eau lors du mouvement de nage.', 'pattes palmées|pieds palmés des oiseaux|webbed feet','face',
      'patte|Doigts;onde|Poussée dans l’eau','La palmure agit comme une surface de propulsion'],
    ['nageoire-caudale','Nageoire caudale des poissons','La queue peut fournir une grande part de la poussée. Sa forme et ses mouvements varient selon le mode de nage.', 'nageoire caudale des poissons|nageoire caudale du poisson|fish tail fin','flux',
      'poisson|Corps;vecteur|Battement;eau|Poussée','La forme de la queue varie entre espèces'],
  ]),
  special('oeil-compose','Œil composé d’un insecte','Anatomie et cycles','Perception',
    'Un œil composé comporte de nombreuses unités, les ommatidies. Chacune reçoit la lumière d’une partie restreinte du champ visuel.',
    'œil composé d’un insecte|yeux composés des insectes|ommatidies des insectes|insect compound eye', () => {
      const nid = Array.from({length: 3}, (_, i) => Array.from({length: 4}, (_, j) => {
        const x=49+j*32+i%2*16,y=111+i*28;
        return forme(`M${x} ${y-14}l14 8v14l-14 8-14-8v-14z`,i===1&&j===2?'#dcac69':pale,vert,1.5);
      }).join('')).join('');
      return nid+fleche([145,140],[236,135],brun,1.5,true)+
        forme('M238 118q39-26 78-4l-25 25-5 32-18 2-5-35z','#ead9ad',brun,2)+
        trait([[267,81],[272,111],[275,134],[276,180]],bleu,2)+trait([[289,85],[285,113],[281,136],[279,181]],bleu,2)+
        leg(111,205,'Réseau de facettes')+leg(278,205,'Une ommatidie');
    }, [['facettes|œil composé',[29,91,159,90]],['ommatidie|ommatidies',[232,93,83,87]],['lumière|champ visuel',[259,73,44,98]]], 'Le détail n’est pas à l’échelle'),
  ...serie('Anatomie et cycles','Alimentation',[
    ['rumination','Rumination des bovins','L’aliment peut revenir du réticulo-rumen vers la bouche, être remâché puis réavalé. Le contenu poursuit ensuite sa digestion.', 'rumination des bovins|rumination d’un bovin|rumination d’une vache|ruminant digestion','boucle',
      'feuille|Végétaux;cellule|Réticulo-rumen;bec|Remâcher;vie|Digestion','Le schéma représente un retour vers la bouche'],
    ['dentition-carnivore','Dents carnassières','Chez de nombreux carnivores de l’ordre des Carnivora, deux dents spécialisées cisaillent les aliments en passant l’une contre l’autre.', 'dents carnassières|dent carnassière|carnassial teeth','etages',
      'patte|Carnivore;os|Dent du haut;os|Dent du bas;fusion|Cisaillement','Les carnassières ne sont pas les crocs'],
  ]),
];

export const comportements = [
  ...serie('Comportements et habitats','Déplacements et signaux',[
    ['migration-oiseaux','Migration des oiseaux','Des oiseaux se déplacent de façon saisonnière entre régions. Des étapes de repos et de ravitaillement peuvent rythmer le trajet.', 'migration des oiseaux|migration saisonnière des oiseaux|bird migration','boucle',
      'nid|Reproduction;oiseau|Trajet;feuille|Hivernage;carte|Retour','Toutes les espèces ne migrent pas'],
    ['echolocation','Écholocation des chauves-souris','De nombreuses chauves-souris émettent des sons et utilisent les échos pour se repérer. Le délai donne une information sur la distance.', 'écholocation des chauves-souris|écholocation d’une chauve-souris|bat echolocation','boucle',
      'onde|Émission;montagne|Obstacle;hautparleur|Écho;horloge|Délai','L’écho revient après l’émission'],
    ['banc-poissons','Nage en banc','Des poissons ajustent leur mouvement à celui de leurs voisins. Un banc peut changer de direction sans chef désigné.', 'nage en banc de poissons|banc de poissons|schooling fish|fish school','reseau',
      'poisson|Voisin A;poisson|Voisin B;vecteur|Direction;poisson|Voisin C','Des interactions locales organisent le mouvement'],
    ['parade','Parade nuptiale animale','Différents animaux utilisent des postures, couleurs, sons ou mouvements lors de la parade. Le rôle exact dépend de l’espèce.', 'parade nuptiale animale|parade nuptiale d’un oiseau|comportement de parade nuptiale|courtship display','rassemble',
      'plume|Plumage;onde|Son;cycle|Mouvement;oeil|Signal','Une espèce peut combiner plusieurs signaux'],
    ['danse-abeilles','Danse frétillante des abeilles','Chez l’abeille domestique, l’orientation de la partie frétillante indique une direction relative au soleil. Sa durée donne une indication de distance.', 'danse frétillante des abeilles|danse des abeilles|waggle dance','rassemble',
      'soleil|Soleil;horloge|Durée;insecte|Danse;carte|Site','Direction et distance ne sont pas codées de la même façon'],
  ]),
  ...serie('Comportements et habitats','Survie et protection',[
    ['hibernation','Hibernation animale','Pendant l’hibernation, le métabolisme diminue et l’animal économise son énergie. Des réveils périodiques sont possibles.', 'hibernation animale|métabolisme en hibernation|animal hibernation','etages',
      'feuille|Réserves;montagne|Saison froide;lune|Métabolisme réduit;soleil|Reprises','L’hibernation n’est pas un sommeil ordinaire'],
    ['autotomie','Autotomie de la queue','Certains lézards peuvent se séparer d’une partie de leur queue. La queue détachée peut distraire le prédateur ; une repousse est parfois possible.', 'autotomie de la queue|autotomie chez les lézards|tail autotomy','flux',
      'avertir|Menace;serpent|Séparation;vecteur|Fuite','L’autotomie a un coût et ne concerne pas tous les lézards'],
    ['camouflage','Camouflage animal','La forme, la couleur ou le motif rend l’animal moins facile à distinguer du décor. L’effet dépend du fond et de l’observateur.', 'camouflage animal|camouflage des animaux|animal camouflage','face',
      'oeil|Silhouette visible;feuille|Contre le décor','Même animal, contraste différent selon le milieu'],
    ['mimetisme','Mimétisme batésien','Un organisme relativement inoffensif ressemble à un organisme défendu. Un prédateur peut alors hésiter en se fiant au signal.', 'mimétisme batésien|mimétisme batesien|Batesian mimicry','rassemble',
      'avertir|Modèle défendu;insecte|Ressemblance;miroir|Imitateur;oeil|Observateur','Ressembler au décor n’est pas le même mécanisme'],
    ['predation-affut','Prédation à l’affût','Le prédateur attend dans une position favorable. Une approche de la proie peut déclencher un mouvement bref.', 'prédation à l’affût|chasse à l’affût d’un animal|ambush predation','flux',
      'feuille|Abri;horloge|Attente;oeil|Proie proche;vecteur|Mouvement','L’attente fait partie de la stratégie'],
  ]),
  ...serie('Comportements et habitats','Relations écologiques',[
    ['colonie-fourmis','Colonie de fourmis','Une colonie comprend des individus aux fonctions différentes. L’organisation et le nombre de reproductrices varient entre espèces.', 'colonie de fourmis|organisation des fourmis|ant colony','diffuse',
      'hexagone|Colonie;oeuf|Couvain;insecte|Ouvrières;feuille|Collecte','La colonie répartit différentes tâches'],
    ['domaine-vital','Domaine vital d’un animal','Le domaine vital contient les lieux fréquentés pour des activités régulières. Il n’est pas forcément défendu comme un territoire.', 'domaine vital d’un animal|domaine vital animal|animal home range','reseau',
      'nid|Abri;eau|Eau;feuille|Aliment;patte|Déplacement','La fréquentation n’implique pas une frontière défendue'],
    ['anemone-clown','Poisson-clown et anémone','Le poisson-clown trouve un abri parmi les tentacules. Cette association peut aussi bénéficier à l’anémone, de manières variables.', 'symbiose poisson-clown et anémone|symbiose entre poisson clown et anémone|poisson clown et anémone|poisson clown et l’anémone|clownfish anemone symbiosis','boucle',
      'poisson|Poisson;arbreNature|Anémone;bouclier|Abri;cycle|Échanges','Les bénéfices dépendent des partenaires'],
    ['dispersion-graines','Dispersion des graines par les animaux','Une graine peut voyager accrochée au corps, transportée comme réserve ou ingérée puis rejetée, selon le végétal et l’animal.', 'dispersion des graines par les animaux|dispersion de graines par un animal|zoochorie|animal seed dispersal','diffuse',
      'graine|Graine;patte|Accrochage;feuille|Transport;bec|Ingestion','Les trajets éloignent des graines de la plante mère'],
    ['charognards','Rôle des charognards','Des animaux consomment des restes d’animaux morts. Ils participent au transfert de matière dans l’écosystème.', 'rôle des charognards|alimentation des charognards|écologie des charognards|scavenger role','flux',
      'os|Restes;oiseau|Consommateur;cycle|Matière','La consommation ne signifie pas que l’animal a tué la proie'],
  ]),
];
