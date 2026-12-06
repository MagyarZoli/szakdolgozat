# Hívási gráfok graflet-alapú vizsgálata

Szakdolgozati kutatási repó: Java programok statikus hívási gráfjainak egységes előállítása
több gráfépítési stratégiával, metódus szintű graflet-jellemzők számítása, és ezek felhasználása
hibaelőrejelzésben.

| Kutatási kérdés | Hol készül |
|---|---|
| K1: graflet-eloszlás DECLARED_TYPE vs. CHA mellett | `cg build`, `cg compare` + `cg-graphlet` + `scripts/` |
| Metódusazonosítás, párosítás az adathalmazzal (M3) | `cg match` (`cg-core` `match` csomag) |
| K2: rekurziót kezelő graflet-fogalom | `cg-graphlet` |
| K3: javul-e a hibaelőrejelzés | `scripts/` (Python) |
| K4: hatékony metódus szintű számlálás | `cg-graphlet` (párhuzamos Java) |

## Felépítés

```
callgraph-graphlets/
├── pom.xml              szülő POM (Java 17, közös verziók)
├── cg-core/             eszközfüggetlen mag: modell, builder-interfész, azonosítók, CSV I/O, statisztika
├── cg-builder-soot/     Soot: bájtkód, CHA
├── cg-builder-osa/      OpenStaticAnalyzer: forráskód, deklarált típus (külső program)
├── cg-graphlet/         graflet-számlálás 
├── cg-cli/              parancssori felület → cg-cli/target/cg.jar
├── test-programs/       nyelvi elemekben gazdag mintaprogram + EXPECTED.md
├── config/              eszközbeállítások
├── data/                nyers bemenetek (nincs verziókövetve, csak a leírás)
├── results/             előállított gráfok, mérések (nincs verziókövetve)
└── docs/
    ├── reports/         havi összefoglalók
    └── decisions/       döntésnapló
```

### Hogyan illeszkednek a részek

- Minden gráfépítő a `CallGraphBuilder` interfészt valósítja meg (közös alaposztály:
  `AbstractCallGraphBuilder`, ellenőrzés + időmérés), és `ServiceLoader`-rel töltődik be.
  A CLI egyik eszközt sem ismeri név szerint, új eszközhöz elég egy új modul.
- A builder egy `BuildRequest`-et kap (bemenet fajtája és útvonala, classpath, stratégia,
  hatókör, azonosítóstílus), és egységes `CallGraph`-ot ad vissza.
- A csúcsok azonosítója a `SignatureStyle` szerint készül; az alapértelmezett az OSA
  `LongName` alakja (`pkg.Osztaly$Belso.metodus(ILjava/lang/String;)V`), mert a metódus szintű
  adathalmaz is ezt használja.

## Fordítás

Java 17+ és Maven 3.9+ kell.

```bash
mvn package            # fordítás + tesztek, eredmény: cg-cli/target/cg.jar
mvn package -DskipTests
```

### Kódokumentáció (Javadoc)

Minden osztály, metódus és paraméter magyarul dokumentált; minden csomagnak van
`package-info.java` leírása (a csomag szerepe, az adatfolyam, a beállítások).

Jó kiindulópontok olvasáshoz: `hu.thesis.cg.core.api` (egy futás menete ábrával),
`AbstractCallGraphBuilder` (új builder írása példával), `CsvGraphFormat` (kimeneti formátum).

## Használat

```bash
java -jar cg-cli/target/cg.jar --help
java -jar cg-cli/target/cg.jar tools
```

### Gráf előállítása

A bemenet fajtáját a kapcsoló dönti el: `--bytecode` (jar vagy class-könyvtár) vagy
`--source` (forráskönyvtár). A kettő egyszerre nem adható meg, és minden eszköz csak a
támogatott fajtát fogadja el.

```bash
# Soot, CHA, bájtkódból
java -jar cg-cli/target/cg.jar build -t soot --bytecode app.jar --cp lib/a.jar:lib/b.jar \
     -p myproject --project-version 1.2

# OSA, deklarált típus szerint, forrásból (előtte config/tools.local.properties: osa.home)
java -jar cg-cli/target/cg.jar build -t osa --source path/to/project/src \
     -p myproject --project-version 1.2
```

Fontosabb kapcsolók: `--strategy` (elhagyható, ha az eszköz csak egyet ismer), `--scope`
(`WITH_LIBRARY` alapértelmezés: a könyvtári hívottak `LIBRARY` jelzővel bekerülnek;
`APPLICATION_ONLY`), `--signature-style` (`JVM` | `JAVA`), `-o` kimeneti könyvtár.

Alapértelmezett kimenet: `results/graphs/<projekt>/<verzió>/<eszköz>-<stratégia>/`

### Statisztika, összevetés

```bash
java -jar cg-cli/target/cg.jar stats results/graphs/myproject/1.2/osa-declared_type \
                                     results/graphs/myproject/1.2/soot-cha
```

### Párosítás az adathalmazzal

```bash
java -jar cg-cli/target/cg.jar match results/graphs/myproject/1.2/soot-cha \
     --dataset data/dataset/myproject-1.2-Method.csv
# ha egy fájlban több projekt / verzió van:
     --filter Project=myproject --filter Version=1.2
```

Az azonosító oszlopa alapértelmezésben `LongName` (OSA / SourceMeter); más adathalmaznál
`--id-column`, `--file-column`, `--line-column`. Kimenet: `<gráf>/match/matches.csv`
(soronként egy adathalmaz-metódus: státusz, szint, ok, cél, nyelvi jelzők) és
`match-summary.json` (arány, lefedettség, szintek, okok). A párosítás szintjeit és okait a
`docs/decisions/0004-parositas.md` írja le.

### Két gráf összevetése

```bash
java -jar cg-cli/target/cg.jar compare results/graphs/myproject/1.2/osa-declared_type \
                                       results/graphs/myproject/1.2/soot-cha
```

Kimenet: `results/graphs/myproject/1.2/compare-osa-declared_type-vs-soot-cha/` →
`node-matches.csv`, `edges-only-a.csv`, `edges-only-b.csv`, `compare-summary.json`
(közös / csak A / csak B párok, Jaccard-hasonlóság).

## Kimeneti formátum

| Fájl | Oszlopok |
|---|---|
| `nodes.csv` | `id,class,method,params,return,file,line,flags` (params `;`-vel, flags `\|`-vel elválasztva) |
| `edges.csv` | `source,target,kind,line` |
| `meta.json` | eszköz, verzió, stratégia, bemenet, hatókör, projekt, időbélyeg, futásidő, méretek |

Jelzők: `CONSTRUCTOR, STATIC_INIT, STATIC, ABSTRACT, SYNTHETIC, LAMBDA, ANONYMOUS_CLASS,
INNER_CLASS, LIBRARY, PHANTOM`. Él fajták: `STATIC, VIRTUAL, INTERFACE, SPECIAL, DYNAMIC,
STATIC_INIT, OTHER, UNKNOWN`.

Pythonból:

```python
import pandas as pd
nodes = pd.read_csv("results/graphs/sample/1/soot-cha/nodes.csv")
edges = pd.read_csv("results/graphs/sample/1/soot-cha/edges.csv")
```

## Eszközbeállítások

`config/tools.properties` a közös alapértékek; a gépenkénti útvonalak a gitignore-olt
`config/tools.local.properties` fájlba (minta: `tools.local.properties.example`) vagy
`CG_<KULCS>` környezeti változóba kerülnek (pl. `CG_OSA_HOME`).

## Új gráfépítő hozzáadása

1. Új modul `cg-builder-<név>`, függőség: `cg-core` + az eszköz.
2. Osztály `extends AbstractCallGraphBuilder`, a `populate` metódusban a gráf feltöltése
   (`NodeFactory`-val a csúcsok, `CallEdge` az élek).
3. `src/main/resources/META-INF/services/hu.thesis.cg.core.api.CallGraphBuilder` → az osztály neve.
4. A szülő POM `<modules>` listájába és a `cg-cli` függőségei közé (`runtime` scope).