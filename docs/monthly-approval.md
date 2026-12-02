# Kuukausittainen tuntien hyväksyntä

Kuukauden ensimmäisenä työpäivänä klo **14.00 puhelimen paikallista aikaa** tulee
erillinen **Hyväksy tunnit** -ilmoitus. Työpäivä tarkoittaa maanantaita–perjantaita
Suomen pyhäpäivät huomioiden. Työnantajakohtaista työvuorokalenteria ei ole käytössä.
Ilmoituskanava ja tunniste ovat erilliset aamu- ja iltaleimauksista. Androidin
ilmoituslupa tarvitaan; ilman täsmällisten hälytysten lupaa käyttöjärjestelmä voi
viivästyttää toimitusta. Aikataulu palautetaan käynnistyksen, sovelluspäivityksen,
kellon tai aikavyöhykkeen muutoksen yhteydessä.

Ilmoitus avaa sovelluksen hyväksyntänäkymän. Sama näkymä löytyy etusivun
**Hyväksy edellisen kuukauden tunnit** -painikkeesta, joka näkyy vain palvelimen
vahvistettua vähintään yhden hyväksyntää odottavan jakson. Painike on piilossa
latauksen ja hakuvirheen aikana sekä kaikkien jaksojen ollessa hyväksyttyjä.
Piilotus ei itsessään ilmoita tunteja hyväksytyiksi. Tila tarkistetaan etusivulle
palatessa, tilin vaihtuessa ja onnistuneen hyväksynnän jälkeen. Näytetään edellisen
kuukauden aikana päättyneet toteumajaksot (jaksotyyppiid 2). Jos palkanmaksujakso
poikkeaa kalenterikuukaudesta, näytetään sen oikea alku- ja loppupäivä; jos jaksoja
on useita, ne voi valita yksitellen. Keskeneräiseen kuukauteen päättyviä jaksoja
ei hyväksytä. Vanha ilmoitus säilyttää alkuperäisen kohdekuukautensa.

Yhteenveto sisältää palvelimen **Toteuma**, **Luetut**, **Tase** ja **Työpäivät**
-arvot. Näitä ei lasketa puhelimen leimaushistoriasta. Näkymän avaaminen, jakson
vaihto ja Päivitä tiedot ovat vain lukuoperaatioita. Vain **Hyväksy** lähettää
hyväksynnän. Painike säilyy näkyvissä mutta pois käytöstä pyynnön aikana ja
virheen jälkeen. Vasta palvelimen vahvistama hyväksyntä korvaa sen
**Hyväksytty**-tilalla. Olemassa oleva hyväksyntä näytetään samoin; perumistoimintoa
ei ole. Tarkistetun, valmistetun tai siirretyn jakson hyväksyminen on estetty.

Ennen kirjoitusta jakso luetaan uudelleen. Jos henkilö, rajat tai yhteenveto
muuttuivat, käyttäjän tulee päivittää ja tarkistaa tiedot. Tuplapainallukset on
estetty. Epäselvää verkkovirhettä ei yritetä automaattisesti uudelleen. Käyttäjän
tulee ensin päivittää palvelimen tila. Jo hyväksyttyyn jaksoon ei lähetetä uutta
kirjoitusta. Esihenkilön valmistelu- ja siirtotoiminnot eivät kuulu näkymään.
Demotilassa oikean palvelun hyväksyntätoiminto on estetty.

## Puuttuvat päivämerkinnät

Etusivulta voi avata arkipäivien tarkistuksen myös hyväksynnän jälkeen. Viime kuulta
tarkistetaan koko kalenterikuukausi, tältä kuulta eiliseen asti Suomen aikaa.
Tarkistus huomioi maanantain–perjantain, Suomen pyhät, joulu- ja juhannusaaton
sekä Tuntivelhon arki- ja juhlapyhiksi merkitsemät päivät.

Yksikin oma leimaus, luettu tai toteutunut vuoro tai päivälle osuva poissaolo riittää.
Poissaolon lajia ei tarvitse valita puhelimessa. Tarkistus käyttää palvelimen tietoja.
Jos tietolähteen haku epäonnistuu, näkymä kertoo tarkistuksen epäonnistuneen.
Puuttuvat päivät näytetään päivämäärinä. Jakson voi hyväksyä erillisellä vahvistuksella,
jos tyhjät päivät ovat tarkoituksellisia.

**Lisää vuoro** avaa unohtuneen työvuoron lomakkeen valitulle päivälle omilla
oletusajoilla ja tauolla. **Tallenna työvuoro** tarkistaa uudelleen päivän ja
kirjausoikeuden ennen jälkikirjausta. Onnistunut tallennus päivittää tarkistuksen.
Hyväksytyn tai lukitun jakson päivät voi tarkistaa **Avaa Tuntivelho** -linkistä.

## Puuttuvan painikkeen selvittäminen

Asetusten **Tuntien hyväksynnän vianmääritys** näyttää, epäonnistuiko haku,
puuttuuko päättynyt toteumajakso, onko tila tuntematon vai ovatko jaksot jo
hyväksyttyjä/lukittuja. **Tarkista hyväksyntätila** tekee vain lukuhaun.
**Kopioi vianmääritystiedot** kopioi version, kohdekuukauden, turvalliset virhekoodit
ja jaksojen lukumäärät. Raporttiin ei kopioida raakavastausta, henkilötunnisteita,
kirjautumistietoja, jaksojen nimiä tai tuntimääriä.

Hakuvirhe ja puuttuva jakso näytetään myös etusivulla. Jos jakso on varmasti
hyväksymätön mutta yhteenvedosta puuttuu kenttä, etusivun tarkistusnäkymän voi
avata. Varsinainen Hyväksy-painike pysyy pois käytöstä, kunnes kaikki kirjoitukseen
tarvittavat tiedot on saatu. Ilmoituksen kellonaika 14.00 ei rajoita näkymän avaamista.

Sovellus hakee ensin jaksojen perustiedot. Se lukee hyväksyntätilan ja yhteenvedon
erikseen jokaiselta kohdekuukauden toteumajaksolta. Tarkempi haku välittää listalta saadun henkilötunnisteen.
Tunniste luetaan joko `jaksohenkilo.henkiloid`-kentästä tai ylätason `henkiloid`-kentästä;
ristiriitaiset tunnisteet ja henkilön vaihtuminen estävät hyväksynnän. Hyväksyntänäkymä
kertoo erikseen, puuttuuko henkilö, hyväksyntätila vai jokin nimetty yhteenvetoarvo.
Sen kopioitava raportti kuvaa juuri tarkemman haun puutteita ilman tuntimääriä tai tunnisteita.

## Rajapinnan lähde

Finago Mobiilin julkinen selainversio tarkistettiin 2.12.2026. Se käyttää
`/mobiili/backend/public/graphql`-osoitetta. Vanha `/tvv-mobile/`-rajapinta palautti
HTTP 404:n. Mobiilirajapinta vastasi tyhjillä tunnuksilla tehtyyn kirjautumispyyntöön
HTTP 200:lla ja hylkäsi tunnukset. Ilman istuntoa tehty jaksohaku palautti HTTP 401:n.

Android lähettää kirjautumisen palauttaman tunnisteen sellaisenaan
`Authorization`-otsakkeessa. Hyväksyntähaun kirjautuminen ja sitä seuraavat
pyynnöt käyttävät samoja istuntoevästeitä. Samanaikainen saldohaku saa oman istuntonsa.
Lukupyynnöt lähetetään JSON-taulukkona, kirjautuminen ja hyväksyntä JSON-objektina.
Vianmäärityksen `stage` kertoo, epäonnistuiko kirjautuminen (`login`),
jaksolista (`period_list`) vai jakson tarkempi haku (`period_detail`).

- https://app.tuntivelho.com/mobiili/
- https://app.tuntivelho.com/mobiili/static/js/main.36cb9c4e8af14bea7e0e.js
- `kellokorttiTyovuorot` / `tyovuorot(from, to, skipRealtimeInterval: false)`
- `jaksoById(jaksoid, henkiloid)` ja `hyvaksyJakso(jaksoid, value: true)`
- `JaksoFields` sekä `KertymaFields`: yhteenvedon skalaarit renderöidään
  palvelun käyttöliittymässä suoraan, joten myös Android säilyttää niiden esitysmuodon.

Julkinen lähdekoodi vahvistaa kyselyiden muodon, ei käyttäjän palvelinoikeuksia.
Palvelimen palauttamat oikeus- ja validointivirheet näytetään käyttöliittymässä.

## Testaus

`ApprovalRepositoryTest`, `ApprovalControllerTest`, `ApprovalCalendarTest`,
`ApprovalScreenTest` ja `ApprovalNotificationTest` käyttävät vain keksittyjä
jaksoja ja simuloituja vastauksia. Testit kattavat kuukauden rajat, viikonloput,
pyhäpäivät, paikallisen kellonajan, ilmoituksen erillisyyden, lukuoperaatiot,
vahvistetun hyväksynnän, virheet, puuttuvan vahvistuksen, muuttuneet tiedot,
tuplapainallukset ja epäselvän verkkotuloksen.

Oikeita tuotantotunteja ei hyväksytä eikä hyväksyntöjä peruta testauksessa.

Paikallinen tarkistus 10.9.2026: `:app:testDebugUnitTest :app:assembleDebug
:app:verifyRoborazziDebug :app:lintDebug` onnistui. 56 testiä, 0 epäonnistumista,
0 testivirhettä; lint 0 virhettä (33 varoitusta). Laiteasennusta tai oikean
käyttäjätilin hyväksyntää ei käytetty tarkistuksena.
