import { join } from 'node:path';
import { cle,enregistrer,existant,fichiers,lire,oral,racine,tech } from './commun.mjs';

// L’inventaire est une liste positive d’outils et d’appels utiles en local.
// Aucun exemple de prise de contrôle, d’administration distante ou de contournement.
const clis = new Set(`awk base32 base58 base64 basename bc b2sum b3sum bat bcc bison blkid blockdev brotli bsdcat bzip2 bzcat cat chafa checksum chgrp chrt chronyc cksum column comm cmp cp cpio csvcut csvformat csvjson csvlook csvsort csvstat cut date ddrescue df diff diff3 dirname dircolors dos2unix dot duf du e2label echo ed eject env envsubst eqn expand exa eza factor fd file find flock fold fontconfig fontforge fmt free fzf gawk gcc g++ gdbus getconf getent gettext ghci gnuplot gofmt gprof gspell grep groff groups gzip head hexdump highlight i3-msg id infotocap infocmp identify imagemagick ipcs iostat join jq jot jpegoptim less link ln locale localedef logname lscpu lsblk lsd lshw lslk lsof lspci lsscsi lsusb lz4 lzcat lzip lzma make makedepend man mandb mcat mediainfo mesg meson mktemp more mpage namei ncdu ngettext nice nl nm nproc numfmt objdump od pandoc paste patch patchelf pdfdetach pdfinfo pdftotext perl pfbtops pgmcat pidstat pipdeptree pmap pngcheck pngquant pod2man pr printenv printf ps pstree pv pygmentize python3 readelf readlink realpath recode rename rev rg rustfmt sbt seq sed sha1sum sha224sum sha256sum sha384sum sha512sum shellcheck shfmt size sort split sponge stat stdbuf strings stty sum tac tail tar taskset tcsh tclsh tee tempfile test tic time timedatectl timew tload toe top tput tr tree tset tsort tty type tzselect uname unexpand uniq units unrar unxz unzip uptime uuidgen vdir vmstat w watch wc whereis which who whoami xargs xxd xz xzcat yacc yq zipinfo zstd zstdcat`.split(/\s+/u));
const actuels = new Set(`arch arp ar asa base32 basename blkid bpf cgroups chattr chmod chown chroot close clone copy_file_range cut dmesg dup dup2 dup3 echo execve execveat exit fadvise fallocate fcntl fdisk find flock fork free fsync futex getopts grep head ip kill lseek ls lscpu madvise mmap mmap2 mount mv nice nohup open openat openat2 pipe pipe2 poll prctl printf ps pwd read readlink readlinkat rename renameat renameat2 rm rsync sed sh sort stat statx sync tail tar tee time timeout touch tr umask uname uniq unlink wait wait4 waitid waitpid wc which write xargs xxd`.split(/\s+/u));
const anciens = (n,ind)=>actuels.has(n)||existant(n,`commande ${n}`,`commande Linux ${n}`,`appel système ${n}`,`appel ${n}`,`Linux ${n}`,`${n} Linux`,`${n} ${ind}`,`appel noyau ${n}`);
const rassurant = /\b(?:LD_PRELOAD|LD_LIBRARY_PATH|ssh|shred|systemctl|password|sudo|root |root$|chroot|daemon|encrypt|scan for|exploit|intru|inject|spoof|socket filter|packet capture|disable|reset|delete|remove all|wipe|intercept|superuser|unmount|proxy|sandbox escape)\b/iu;
const motsC = /^(?:preadv?2?|pwritev?2?|process_vm_|kexec|kcmp|add_key|request_key|keyctl|reboot|setns|unshare|bpf|iopl|ioperm|init_module|finit_module|delete_module|modify_ldt|perf_event_open|ptrace|migrate_pages|move_pages|userfaultfd|memfd_secret|seccomp|tgkill|tkill|fanotify_|acct|capget|capset|setuid|setgid|setgroups|setres|setreuid|setregid|personality|mount|umount|swapon|swapoff|vhangup|quotactl|lookup_dcookie|pivot_root|fhandle|open_by_handle|name_to_handle|setfsuid|setfsgid|sethostname|setdomainname|io_uring_|klogctl|syslog|sysctl|create_module|query_module|uselib|sysfs|chroot|linkat|unlinkat|setxattr|lsetxattr|fsetxattr|removexattr|fremovexattr|lremovexattr)$/u;
const roff = (s) => s.replace(/\\f(?:\[[^\]]+\]|[RIBP])/gu,'').replace(/\\[&c]/gu,'').replace(/\\\(em/gu,'—').replace(/\\\(mi|\\-/gu,'-').replace(/\\e/gu,'\\').replace(/\\(?:n| )/gu,' ').replace(/\\s[+-]?\d+/gu,'').replace(/\s+/gu,' ').trim();
const texteRoff = (s) => s.replace(/\\\r?\n[ \t]*/gu,' ').split('\n').map(l=>{
  if (/^\.\s*\\"|^\."/u.test(l))return '';
  if (/^\.(?:B|I|BR|IR|BI|RB|RI|IB|SM|SB)\s+/u.test(l)) {
    const typ=l.slice(1,l.indexOf(' ')), parts=l.slice(l.indexOf(' ')+1).match(/"[^"]*"|[^\s]+/gu)||[];
    return parts.map(p=>p.replace(/^"|"$/gu,'')).join(typ.length===2?'':' ');
  }
  return /^\./u.test(l)?' ':l;
}).join('\n');
const natureLinux = [
 ['Temps et horloges',/clock|timer|time|sleep|alarm|adjtime|nanos|timespec/iu], ['IPC et synchronisation',/poll|select|sem|shm|eventfd|msg|epoll|sig|splice|tee/iu],
 ['Stockage et descripteurs',/file|dir|stat|attr|sendfile|fd|seek|getdents|readahead|sync/iu], ['Mémoire virtuelle',/mem|map|page|lock|brk|mincore/iu],
 ['Processus et ordonnanceur',/proc|sched|pid|cpu|getuid|gid|resource|rlimit|rusage|getp|nice/iu], ['Sockets locales et réseau',/socket|sock|recv|send|listen|accept|peername|bind|inet|shutdown/iu],
];
const maison = { splice:'Transfère des données entre deux descripteurs lorsque l’un désigne un tube.', tee:'Duplique une portion du contenu d’un tube vers un autre tube, sans consommer le premier.',
  sendfile:'Copie des octets entre descripteurs dans le noyau. Le résultat compte les octets effectivement transférés.',
  eventfd:'Expose un compteur d’événements de 64 bits comme un descripteur surveillable.', timerfd_create:'Signale les expirations d’une minuterie via un descripteur que l’on peut attendre.',
  signalfd:'Lit des signaux sélectionnés sous forme d’enregistrements sur un descripteur.', epoll_create:'Crée l’instance dans laquelle enregistrer les descripteurs surveillés.',
  epoll_ctl:'Ajoute, modifie ou retire un descripteur de l’ensemble surveillé.', epoll_wait:'Attend et retourne les événements prêts ; le résultat compte les entrées remplies.',
  mincore:'Indique quelles pages du mappage sont résidentes à l’instant demandé.', msync:'Synchronise un mappage de fichier avec le stockage selon les drapeaux fournis.',
  mremap:'Change la taille d’une projection mémoire ; selon les options, elle peut aussi changer d’adresse.',
  getdents:'Remplit un tampon d’entrées de répertoire empaquetées, de taille variable.', readahead:'Demande une lecture anticipée d’une zone du fichier dans le cache.',
  getrlimit:'Distingue la limite souple appliquée et sa borne dure.', getrusage:'Interroge les compteurs d’utilisation de ressources d’un processus ou de ses enfants.',
  nanosleep:'Endort le fil appelant pour une durée relative. Une interruption peut laisser un reste.',
  clock_nanosleep:'Attend relativement ou jusqu’à un instant absolu sur l’horloge sélectionnée.',
  getrandom:'Remplit un tampon d’octets aléatoires fournis par le système ; le retour indique combien d’octets ont été écrits.',
  readv:'Lit dans plusieurs tampons selon leur ordre dans le vecteur.', writev:'Regroupe plusieurs tampons dans une même écriture vectorielle.',
  getsockname:'Lit l’adresse locale déjà liée à la socket.', getpeername:'Lit l’adresse du pair d’une socket connectée.', socketpair:'Le tableau de sortie reçoit les deux descripteurs de sockets connectées entre elles.' };
const liens = { linux:'ae6b221882ce71ba82fcdbe02419a225111502f0', tldr:lire(join(tech,'tldr.pin')).match(/\b[a-f0-9]{40}\b/u)[0] };
const lesFiches = [];
const groupes = new Set();
for (const section of [2,3]) {
  const dossier=join(racine,'linux',`man${section}`);
  for(const fichier of fichiers(dossier)){
    const name=fichier.replace(/\.[23]$/u,'');
    if(!/^[a-z][a-z0-9_]+$/u.test(name)||/^(?:fanotify_|io_uring_|process_vm_|inotify_|landlock_|mount_|fsconfig)/u.test(name)||motsC.test(name)||anciens(name,section===2?'appel système':'fonction C')||/^old|(?:32|64|_time64|_chk|_r|_l|_unlocked)$/u.test(name))continue;
    if(section===3&&!/^(?:aio_|pthread_|thrd_|cnd_|sem_|mtx_|posix_|glob|fnmatch|iconv|locale|str|wcs|mb|mbr|wc|btowc|wcto|realpath|scandir|opendir|readdir|dirfd|closedir|dir|fopencookie|fmemopen|open_memstream|fwide|tmpfile|tty|term|tc|cf|regex|regcomp|regexec|dladdr|dlerror|inet_|getaddrinfo|gai_|freeaddrinfo|posix_spawn|wordexp|setlocale|uselocale|newlocale|freelocale|nl_langinfo|malloc|calloc|realloc|free|aligned_alloc|epoll|qsort|bsearch|tdestroy|tsearch|tfind|tdelete|hcreate|hsearch|hdestroy|lsearch|lfind|backtrace|gettext|dgettext|dngettext)/u.test(name))continue;
    const man=lire(join(dossier,fichier));
    if(/^\.so\b/mu.test(man)&&!/^\.SH SYNOPSIS/mu.test(man))continue;
    const name0=roff(texteRoff(man.match(/^\.SH NAME\s+([\s\S]+?)^\.SH /mu)?.[1]||''));
    const nomCond=name0.split(/\s+-\s+/u);
    if(nomCond.length!==2||!nomCond[1]||nomCond[1].length>133||rassurant.test(nomCond[1]))continue;
    const canon = nomCond[0].split(/[,\s]+/u).filter(s=>/^[a-z][a-z0-9_]+$/u.test(s));
    if(!canon.includes(name))continue;
    const famille=canon.map(n=>n.replace(/(?:at|32|64|_r|_l|_unlocked|2|3|4|5)$/u,'')).sort().join('-');
    if(groupes.has(famille)||canon.some(k=>k!==name&&anciens(k,'')))continue;
    const syn=roff(texteRoff(man.match(/^\.SH SYNOPSIS\s+([\s\S]+?)^\.SH /mu)?.[1]||''));
    const methode=syn.match(new RegExp(`(?:^|[;> ])([a-zA-Z_][\\w *]{1,41}\\*?\\s+)${name}\\s*\\(([^;]+?)\\)\\s*;`,'u'));
    if(!methode) continue;
    const ret=methode[1].trim().split(/\s+/u).slice(-3).join(' ');
    if(ret.length>27 || /\bnoreturn\b/u.test(ret))continue;
    const params = methode[2].replace(/["']/gu,'').replace(/\s+/gu,' ').replace(/ +,/gu,',').trim();
    const rubrique=natureLinux.find(([,r])=>r.test(name))?.[0]||(section===2?'Interfaces avec le noyau':'Bibliothèque C sur Linux');
    const bruts = params==='void'?[]:params.split(',').map(s=>s.trim());
    if(bruts.length>8 || bruts.some(t=>t.length>79 || /[\\<>]/u.test(t)))continue;
    const forme = bruts.map(s=>{
      const fin=s.match(/([\w_]+)(?:\[[^\]]*\])?$/u)?.[1]||s;
      return {nom:fin,type:s.slice(0,-fin.length).trim()||s,retour: !!({epoll_wait:['events'],readv:['iov'],clock_gettime:['tp'],gettimeofday:['tv','tz'],socketpair:['sv'],getrusage:['usage'],getrlimit:['rlim'],getresuid:['ruid','euid','suid'],getresgid:['rgid','egid','sgid'],getitimer:['curr_value'],times:['buf'],getrandom:['buf'],mincore:['vec'],getcpu:['cpu','node'],clock_getres:['res'],nanosleep:['rem'],clock_nanosleep:['remain']}[name]?.includes(fin))};
    });
    const entree = forme.filter(f=>!f.retour).map(({nom,type})=>[nom,type]);
    const sortie = (ret==='void'?[]:[[ret,ret]]).concat(forme.filter(f=>f.retour).map(({nom,type})=>[nom,type]));
    const tpe = section===2?'appel système':'interface libc';
    const synopsis=`${ret} ${name}(${params})`;
    if(!entree.length&&!sortie.length)continue;
    const bref=maison[name];
    const lib='« '+nomCond[1]+' »';
    const description=`${bref?bref+' ':`Le manuel Linux décrit ${name} ainsi : ${lib}. `}Signature C : ${synopsis}. ${forme.some(f=>f.retour)?'Les pointeurs de sortie signalés désignent des données écrites par l’appel.':`Le type ${ret} décrit le résultat dans la signature.`}`;
    lesFiches.push({cle:`c-${cle(name)}`,rubrique,nom:`${name}() · ${section===2?'système':'libc'}`,alias:[`${tpe} Linux ${name}`,`fonction ${name} du système Linux`],description,
       pied:`Linux · section ${section} du manuel · ${forme.length} paramètre(s)`,
       source:{ref:'Linux man-pages',url:`https://github.com/mkerrisk/man-pages/blob/${liens.linux}/man${section}/${fichier}`,path:`${name}(${section})`,citation:!bref},
       figure:{modele:'contrat',entree:entree.length?entree:[['appelant','objet']],sortie:sortie.length?sortie:[['effet de l’appel','action']],pivot:name,portee:`${ret} ${name}`,exemple:nomCond[1]}});
    groupes.add(famille);
  }
}

const exeDefs = ['pages.fr','pages'];
for(const commande of [...clis].sort()){
  if(anciens(commande,'commande'))continue;
  const secteurs=['linux','common','android'];
  let issu, chemin;
  for(const langues of exeDefs){
    for(const plate of secteurs){
      const nom=`${langues}/${plate}/${commande}.md`;
      try { issu=lire(join(tech,'tldr',nom)); chemin=nom; break; } catch(e) { if(e.code!=='ENOENT')throw e; }
    }
    if(issu)break;
  }
  if(!issu)continue;
  const titre = issu.split('\n').filter(s=>s.startsWith('> ')).map(s=>s.slice(2).trim()).find(s=>!/^See also|Voir aussi|More information|Plus d'informations/u.test(s));
  if(!titre||rassurant.test(titre))continue;
  const cas = [...issu.matchAll(/^- ([^\n]+)\n\n`([^`\n]+)`/gmu)].map(a=>[a[1].replace(/:$/u,'.'),a[2]])
    .filter(([but,ex])=>ex.startsWith(commande+' ')&&!rassurant.test(but+' '+ex)&&!/[|&>,`;]|\$\(/u.test(ex.replace(/\{\{[^}]+\}\}/gu,''))&&ex.length<145);
  if(!cas.length)continue;
  const clean=s=>s.replaceAll('`','').replace(/<https?:[^>]+>/gu,'').trim();
  const materiel=/^(?:lsblk|lshw|lspci|lsusb|lsscsi|vmstat|iostat|pidstat|pmap|pstree|top|tload)$/u.test(commande);
  const technique=/^(?:gcc|g\+\+|bison|nm|readelf|objdump|size|strings|patchelf|make|meson|gprof)$/u.test(commande);
  const famille = materiel?'Observation de la machine':technique?'Chaîne de compilation':'Commandes et formats';
  const [but,ex0]=cas[0];
  const syntaxe = ex0.replace(/\{\{\[([^|]+)\|([^\]]+)\]\}\}/gu,'$2').replace(/\{\{([^}]+)\}\}/gu,(_,t)=>`<${t.replace(/^(path\/to\/|chemin\/vers\/)/gu,'')}>`);
  const tokens = syntaxe.match(/<[^>]+>|[^\s]+/gu)?.slice(1)||[];
  const exemple = cas.slice(0,3).map(([s,e],i)=>`Cas ${i+1} : ${clean(s)} (${e.replace(/\{\{([^}]+)\}\}/gu,'<$1>')})`).join(' ');
  const article = chemin.startsWith('pages.fr/') ? 'Aide-mémoire francophone' : 'Aide-mémoire (anglais)';
  lesFiches.push({cle:`cli-${cle(commande)}`,rubrique:famille,nom:`${commande} · commande locale`,alias:[`commande Linux ${oral(commande)}`,`commande ${oral(commande)} du terminal`],
    description:`${article} : ${clean(titre)} ${exemple} Les chevrons indiquent une valeur à substituer ; aucun accès externe n’est nécessaire pour lire le schéma.`,
    source:{ref:'tldr-pages (CC BY 4.0)',url:`https://github.com/tldr-pages/tldr/blob/${liens.tldr}/${chemin}`,path:commande,citation:true},
    pied:syntaxe,figure:{modele:'syntaxe',regle:commande,alternatives:[tokens.map(s=>[s,s.startsWith('-')?'option':s.startsWith('<')?'lien':'texte']),...cas.slice(1,3).map(([,s])=>s.replace(/\{\{\[([^|]+)\|([^\]]+)\]\}\}/gu,'$2').replace(/\{\{([^}]+)\}\}/gu,'<$1>').split(/\s+/u).slice(1).map(s=>[s,s.startsWith('-')?'option':'texte']))].filter(a=>a.length),contexte:clean(but)}});
}
enregistrer('linux',lesFiches);
