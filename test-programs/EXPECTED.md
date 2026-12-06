# Mintaprogram: várt élek kézi ellenőrzéshez

A mintaprogram (`src/main/java/hu/thesis/sample`) célja, hogy a gráfépítők kimenetét kis, ismert
programon kézzel ellenőrizni lehessen. Az azonosítók JVM-stílusúak (az alapértelmezett `--signature-style`).

## Futtatás

```bash
mvn -q package
java -jar cg-cli/target/cg.jar build -t soot --bytecode test-programs/target/sample-app.jar -p sample --project-version 1
java -jar cg-cli/target/cg.jar build -t osa  --source   test-programs/src/main/java        -p sample --project-version 1
java -jar cg-cli/target/cg.jar stats results/graphs/sample/1/osa-declared_type results/graphs/sample/1/soot-cha
java -jar cg-cli/target/cg.jar compare results/graphs/sample/1/osa-declared_type results/graphs/sample/1/soot-cha
```

A `compare` kimenetében az 1. pont különbségei így jelennek meg: `edges-only-a.csv`-ben a
`Main.area → Shape.area`, `edges-only-b.csv`-ben a `Main.area → Circle/Square/Triangle.area`.
A 3. pont nyelvi elemei a `node-matches.csv` párosítatlan soraiban, okkal és jelzővel.

## 1. Polimorfizmus: a két stratégia fő különbsége

`Main.area(Shape)` egyetlen `s.area()` hívást tartalmaz.

| Cél | DECLARED_TYPE (OSA) | CHA (Soot) |
|---|---|---|
| `hu.thesis.sample.shapes.Shape.area()D` | ✔ | – (absztrakt, nincs törzse) |
| `hu.thesis.sample.shapes.Circle.area()D` | – | ✔ |
| `hu.thesis.sample.shapes.Square.area()D` | – | ✔ |
| `hu.thesis.sample.shapes.Triangle.area()D` | – | ✔ (pedig sosem példányosítjuk) |

Hasonlóan `Shape.describe()` → `name()`: CHA-nál `AbstractShape.name()` és `Square.name()` is cél.

## 2. Nyelvi elemek, ahol az eszközök várhatóan eltérnek

| Elem | Bájtkódban | Mit figyeljünk |
|---|---|---|
| statikus inicializáló | `AbstractShape.<clinit>()V` | van-e csúcs, és kap-e implicit (`STATIC_INIT`) élt |
| példányinicializáló | a konstruktorba másolva | nincs külön csúcs; a forrás alapú eszköz külön kezelheti |
| lambda | `Features.lambda$lambdas$0(Ljava/lang/Integer;)Ljava/lang/Integer;` | a lambdatörzs `helper(I)I` hívása megjelenik-e, és kitől |
| metódusreferencia | `Features::helper`, `this::toString` | van-e él a hivatkozott metódusra |
| anonim osztály | `Features$1.compare(...)` | `ANONYMOUS_CLASS` jelző; hívja-e valami (a JDK `List.sort` hívja, így csak könyvtárból) |
| belső osztály | `Features$Logger.<init>(Lhu/thesis/sample/features/Features;)V` | a rejtett külső példány paraméter a forrás alapú eszköznél hiányzik → párosítási eltérés |
| generikus | `Features$Box.map(Ljava/util/function/Function;)Lhu/thesis/sample/features/Features$Box;` | típustörlés: a forrásban `Box<R> map(Function<? super T,...>)` |
| enum konstans törzs | `Features$Operation$1.apply(II)I` | CHA: `Operation.apply` hívásnál mindkét konstans cél |
| túlterhelés | `Features.print(I)...`, `Features.print(Ljava/lang/String;)...` | két külön csúcs kell legyen |
| varargs | `Features.sum([I)I` | a forrás alapú azonosító `int...` vagy `int[]` lehet |

A tapasztalt eltéréseket érdemes a havi jelentésbe és a novemberi párosítási kategóriák közé felvenni.
