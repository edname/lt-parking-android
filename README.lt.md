# LT Parking – m.Parking alternatyva: parkavimo apmokėjimas Vilniuje SMS žinute

[English](README.md) · **Lietuviškai** · [Svetainė](https://edname.github.io/lt-parking-android/)

**LT Parking** – nemokama atvirojo kodo Android programėlė, skirta susimokėti
už automobilio stovėjimą Vilniaus gatvėse **SMS žinute numeriu 1332**.
Žemėlapyje matai mokamas zonas ir jų kainas. Paspaudi **Start**, o kai laikas
baigiasi, programėlė pati išsiunčia **Stop**. Paprasta alternatyva visiems,
kurie naudojo **m.Parking**.

Be paskyros, be PIN kodo, be banko kortelės, be reklamų ir be sekimo.

<p>
<img src="site/img/lt-1-map.jpg" width="190" alt="Vilniaus mokamų parkavimo zonų žemėlapis">
<img src="site/img/lt-2-zone.jpg" width="190" alt="Zonos kortelė su mokamomis valandomis ir kainomis">
<img src="site/img/lt-3-start.jpg" width="190" alt="Parkavimo pradžia SMS žinute numeriu 1332">
<img src="site/img/lt-5-active.jpg" width="190" alt="Vykstantis parkavimas su automatiniu Stop">
</p>

## m.Parking nebeveikia – kuo susimokėti už parkavimą?

Daug metų Vilniaus vairuotojai už stovėjimą mokėjo **m.Parking** programėle.
m.Parking nebeveikia: parkavimas perkeltas į **JUDU** – vieną bendrą miesto
judumo programėlę. Jei ieškai, kuo pakeisti m.Parking, yra keli keliai:

| Būdas | Paskyra | Kaip mokama | Pastabos |
|---|---|---|---|
| **JUDU** | reikia | programėlėje | oficiali miesto programėlė, daug funkcijų |
| **UNIPARK** | reikia | kortele, banku, Google Pay ir kt. | komercinė, keli miestai |
| **SMS 1332 ranka** | nereikia | per mobiliojo ryšio sąskaitą | Stop reikia nepamiršti išsiųsti pačiam |
| **LT Parking** | **nereikia** | **SMS 1332**, per mobiliojo ryšio sąskaitą | zonų žemėlapis, automatinis Stop |

## Kodėl sukūrėme LT Parking

Nenorėjome principo „viena programėlė viskam“. Kai parkavimas, viešasis
transportas ir kitos paslaugos yra vienoje programėlėje su viena paskyra,
vienoje vietoje susikaupia daugiau duomenų apie tavo kasdienius judėjimus.
Mes norėjome tik susimokėti už parkavimą – greitai ir be papildomo sekimo.

Patikrinome JUDU 1.11.0 (plačiau:
[`docs/judu-analysis.md`](docs/judu-analysis.md), angliškai). Programėlei
reikia paskyros. Joje yra:

- Firebase Analytics su vartotojo ID ir įjungtu reklamos ID rinkimu;
- Singular rinkodaros atribucijos SDK;
- Microsoft Clarity sesijų analitika;
- Meta (Facebook) SDK.

Sąžiningai: JUDU neprašo vietos fone, o Facebook automatinis įvykių
registravimas išjungtas. Tai nėra šnipinėjimo programa – tiesiog joje daug
daugiau, nei reikia susimokėti už parkavimą.

Todėl padarėme savo, privatumą gerbiančią programėlę: ji naudoja esamą
miesto SMS parkavimo paslaugą (numeris **1332**), viską laiko tavo telefone
ir nekalba su niekuo, išskyrus tavo mobiliojo ryšio operatorių.

### Kodėl ne tiesiog SMS ranka?

Mokėti SMS žinute numeriu 1332 patogu: nereikia paskyros, mokestis
pridedamas prie telefono sąskaitos. Bet rankomis yra dvi problemos:

- **Negalima suplanuoti pabaigos.** Parkavimas tęsiasi, kol išsiunti `Stop`.
  Jei žinai, kad stovėsi valandą, bet pamiršti, moki toliau. Priminimas
  ateina tik maždaug po valandos nuo pradžios, todėl gali **sumokėti už laiką,
  kurio nenaudojai**.
- **Dažnai nežinai, kurioje zonoje esi.** SMS reikia zonos kodo (`M`, `R`,
  `G`, `Z`), o ženklus lengva praleisti. Neteisingas kodas – neteisingas
  tarifas arba bauda.

LT Parking palieka SMS mokėjimą ir išsprendžia būtent šias dvi problemas:
pasirenki, kiek stovėsi, ir programėlė **pati laiku išsiunčia `Stop`** (prieš
tai primindama), o **zonų žemėlapis su tavo vieta** parodo, kurioje zonoje
esi, kiek ji kainuoja ir kada nemokama.

## Ką daro programėlė

- **Zonų žemėlapis** – Vilniaus mokamos zonos savo spalvomis (miesto atvirieji
  duomenys) ir tavo vieta vienu mygtuku.
- **Zonos kortelė** – paspaudi zoną: ar dabar mokama, savaitės mokamos
  valandos ir kainos. Kai zona nemokama, Start išjungtas.
- **Start** – pasirenki automobilį ir 30 min / 1 val. / 2 val. / iki
  nurodyto laiko. SMS numeriu 1332 programėlė išsiunčia pati.
- **Automatinis Stop** – laikui baigiantis programėlė išsiunčia `Stop`;
  prieš tai priminimas ir mygtukai +30 min / +1 val. pranešime.
- **Gyvas pranešimas** – kiek laiko stovi, kiek kainuoja iki šiol ir kiek
  kainuos iki pabaigos, pvz. *Dabar ≈ 1,40 € · iki 13:17 ≈ 3,50 €*.
- **Supranta 1332 atsakymus** – skaito atsakymus (tik iš 1332): patvirtinta,
  jau vyksta (pradėta anksčiau), sustabdyta, klaida.
- **Istorija** – baigti parkavimai su laikais ir apytikslė kaina, šio
  mėnesio suma; saugoma tik telefone.

## Kainos ir zonos (Vilnius)

| Zona | SMS kodas | Mokama | Kaina |
|---|---|---|---|
| Mėlynoji | `M` | Pr–Sk 0–24 | 3,50 € pirma valanda, 4,00 € kitos |
| Raudonoji | `R` | Pr–Š 8–22 | 2,50 € / val. |
| Geltonoji | `G` | Pr–Pn 8–20 | 1,00 € / val. |
| Žalioji | `Z` | Pr–Pn 8–18 | 0,50 € / val. |

Mokama kas 12 min. SMS formatas: `Start R ABC123` numeriu 1332, sustabdyti –
`Stop`. Šaltinis: [judu.lt](https://judu.lt/en/?p=71977), tikrinta
2026-12-19. Daugiau: [`docs/zones-and-payment.md`](docs/zones-and-payment.md).

## Privatumas

- Jokios paskyros, registracijos, telefono numerio ar el. pašto.
- Jokios analitikos, klaidų ataskaitų, reklamos ID ar sekiklių.
- Automobiliai, vykstantis parkavimas ir istorija saugomi **tik tavo
  telefone**.
- Internetu siunčiami tik žemėlapio fragmentai (OpenFreeMap) ir viešas
  Vilniaus zonų žemėlapis. Mokėjimai – įprastos SMS per tavo operatorių.
- Sąžiningai: SMS mokėjimas nėra anonimiškas – 1332 paslauga mato tavo
  telefono numerį, automobilio numerį, zoną ir laiką, kaip ir bet kuris
  parkavimo mokėjimas. LT Parking tik atsisako papildomo sluoksnio: paskyros,
  analitikos, reklamos ID.

## Kodėl programėlė prašo SMS leidimų

SMS yra **vienintelis** mokėjimo būdas: mokestis pridedamas prie mobiliojo
ryšio sąskaitos. Todėl reikia:

- **Siųsti SMS** – išsiųsti `Start <zona> <numeris>` ir `Stop` numeriu 1332.
  Be šio leidimo programėlė tiesiog negali veikti.
- **Gauti SMS** (nebūtina) – perskaityti **tik 1332** atsakymus. Kitos
  žinutės ignoruojamos.

Google Play šiuos leidimus leidžia tik numatytosioms SMS programėlėms, todėl
LT Parking **nėra Google Play**. Ji platinama kaip APK per GitHub.

## Kaip įdiegti

Nereikia root, Google Play ar paskyros – tinka bet kuris Android 8.0+
telefonas.

### Rekomenduojama: per Obtainium (atsinaujina automatiškai)

[Obtainium](https://github.com/ImranR98/Obtainium) diegia programėles tiesiai
iš GitHub ir pats jas atnaujina.

1. Įdiek Obtainium (iš jo GitHub arba F-Droid).
2. Obtainium spausk **Add app** ir įklijuok:
   `https://github.com/edname/lt-parking-android`
3. Spausk **Add**, tada **Install**.
4. Atidaryk LT Parking ir leisk **SMS** (ir vietą, jei nori, kad žemėlapis
   rastų tavo zoną).

Kai išeis nauja versija, Obtainium ją pasiūlys pats. Įdiegus per Obtainium,
Android **neblokuoja** SMS leidimo.

### Rankiniu būdu: atsisiųsti APK

1. Atsisiųsk `lt-parking-<versija>.apk` iš
   [Releases](https://github.com/edname/lt-parking-android/releases/latest) ir
   atidaryk. Jei paklaus, leisk naršyklei diegti programėles.
2. Android 13+ tokiu būdu įdiegtai programėlei blokuoja SMS leidimą
   („ribotas nustatymas“). Atidaryk *Nustatymai → Programos → LT Parking → ⋮
   → Leisti ribotus nustatymus*, tada *Leidimai → SMS → Leisti*. Programėlė
   pati parodo šiuos žingsnius ir atidaro reikiamą puslapį.
3. Atnaujinimai nėra automatiniai: atsisiųsk naują APK ir įdiek ant senojo
   (istorija ir nustatymai lieka).

## Tyrimas

Prieš kurdami išardėme programėles, kuriomis vairuotojai moka už parkavimą –
m.Parking, JUDU, UNIPARK ir ParkavimasMieste – ir pažiūrėjome, kaip jos veikia
ir ką renka: leidimai, SDK, sekikliai, serveriai, privatumo politikos.
Metodas, radiniai ir palyginimas (angliškai):
[`docs/research.md`](docs/research.md).

## Dažni klausimai

**Ar m.Parking dar veikia?** Ne. Parkavimas Vilniuje perkeltas į JUDU
programėlę. Mokėti SMS žinute numeriu 1332 vis dar galima – tuo ir naudojasi
LT Parking.

**Ar reikia registruotis?** Ne. Įvedi tik automobilio numerį, jis saugomas
telefone.

**Kiek kainuoja programėlė?** Nieko. Moki tik už parkavimą pagal miesto
tarifą, per mobiliojo ryšio sąskaitą (operatorius gali taikyti savo SMS
kainą).

**Ar veikia kituose miestuose?** Kol kas tik Vilniuje.

**Ar programėlė oficiali?** Ne. LT Parking – nepriklausomas atvirojo kodo
projektas, nesusijęs su m.Parking, JUDU, UNIPARK, „Susisiekimo paslaugomis“
ar savivaldybe.

## Licencija

GPL-3.0-or-later – žr. [LICENSE](LICENSE).
