# Posnetki zaslona za poročilo

Posneto na emulatorju Medium_Phone (Android 17, 1080 x 2400) iz razhroščevalne
različice te veje. Temni način je prevzet iz sistemske nastavitve emulatorja.

| Datoteka | Kaj kaže |
| --- | --- |
| `01-predmeti-po-nadgradnji.png` | Seznam predmetov. Bitna matematika ima tri poglavja, Diskretna matematika eno; pred to vejo je imela Bitna eno, Diskretna pa nobenega. |
| `02-pot-poglavje-1-tovarna-in-tabela.png` | Konec prvega poglavja: Matfab stopnja *Tovarna bitov* (ikona igralnega plošička) in za njo nova lekcija *Resničnostna tabela*. |
| `03-pot-novi-poglavji-2-in-3.png` | Novi poglavji *Zapis števil in osnove* ter *Bitne operacije nad bajtom* na učni poti. |
| `04-pot-diskretna-matematika.png` | Diskretna matematika z lastno barvo in prvo lekcijo *Računanje po modulu*. |
| `05-igra-resnicnostna-tabela.png` | Igra `resnicnostna_tabela`: izraz in prazen stolpec izhoda. |
| `06-igra-resnicnostna-tabela-preverjeno.png` | Ista igra po pritisku na Preveri: tabela se ovrednoti kot celota, ob igralčevem stolpcu se pokaže pravi. |
| `07-igra-pretvori-osnove.png` | Igra `pretvori_osnove`: tipkovnica ponuja samo števke ciljne osnove, tu dvojiške 0 in 1. |
| `08-igra-pretvori-osnove-preverjeno.png` | Pravilen odgovor 13 → 1101. |
| `09-igra-bitne-operacije.png` | Igra `bitne_operacije`: oba operanda kot desetiško število in osem bitov, spodaj prazen rezultat. |
| `10-igra-bitne-operacije-preverjeno.png` | 255 XOR 15 = 240, rezultat se sproti izpiše tudi desetiško. |
| `11-igra-modularno-kolo.png` | Igra `modularno_kolo`: odgovor se tapne na kolesu z mesti 0 do n-1. |
| `12-igra-modularno-kolo-preverjeno.png` | Pravilen odgovor s potjo do rezultata: 100 * 3 = 300, ostanek pri deljenju s 7 je 6. |
| `13-matfab-zagon-iz-lekcije.png` | **Povezava projektov**: lekcija *Vrata v tovarni* v Chadku, ki zažene Matfab stopnjo. |
| `14-matfab-stopnja-bit01.png` | Matfab teče znotraj Chadka (stopnja `bit_01`, bloki NE, IN, ALI) v ločenem procesu `si.uckoquiz.app:matfab`. |
| `15-matfab-nazaj-v-chadko.png` | Premor v Matfabu z gumbom *Nazaj v Chadko*; napis pride iz Chadka prek `--matfab-exit-label`. |
| `16-matfab-izid-v-chadku.png` | Vrnitev v Chadka z izidom stopnje: dostavljene številke, odstotek in zvezdice. |

## Kako so posnetki nastali

Chadko bere vsebino iz Firestora. Da za posnetke ni bilo treba pisati v skupno
bazo, je bil za čas snemanja zamenjan samo odjemalec vsebine: namesto
`FirestoreContentRepository` je tekel začasen bralnik, ki iste lekcije prebere
naravnost iz sredstev v APK (mapa `content/`, ki je tako ali tako zapakirana
vanj). Igre, lekcije in Matfab so na posnetkih nespremenjeni; napredek je bil
samo v pomnilniku. Ta začasna koda ni del te veje.
