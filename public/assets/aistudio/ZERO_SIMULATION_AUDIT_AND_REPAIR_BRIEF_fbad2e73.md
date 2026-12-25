# ZERO — Auditoría de simulación y plan de reparación 4X

## 1. Dirección de producto (decisión aprobada)

- Género: estrategia espacial 4X.
- Terraformación: integrada como sistema planetario de habitabilidad y adaptación; deja de ser el bucle principal.
- Alcance: reparar simulación, progresión, economía, IA, interfaz y representación visual.
- Fantasía de progresión: planeta de origen → civilización → industrialización → era espacial → expansión interestelar → imperio galáctico.

## 2. Evidencia del repositorio inspeccionado

Los siguientes puntos se han observado en el código del ZIP. Son hallazgos estáticos; no se ha podido ejecutar Gradle en este entorno porque el wrapper necesita descargar Gradle y la conexión de red no está disponible.

### 2.1 Construcción militar sin requisito demográfico

`app/src/main/java/com/example/core/SimMilitary.kt`

- `createFleet(world, owner, ...)` crea y añade una `BattleFleet` sin validar rango, población, infraestructura o tecnología.
- `buildShips(...)` valida `owner.civRank < shipClass.minCivRank` y recursos, pero no valida `owner.totalPopulation` ni la existencia de una civilización funcional.
- `tickMilitary(...)` ejecuta la construcción de IA cada 9 eras para planetas con `civRank >= 6`; sus requisitos de construcción comprueban energía y biomasa, pero no población.
- `syncLegacyCombatFleetCount(...)` mantiene un contador heredado paralelo a las flotas reales.

### 2.2 Estaciones y transportes sin validación demográfica

`app/src/main/java/com/example/core/SimFrontier.kt`

- `areStationsAndTransportsUnlocked(...)` permite el acceso por `civRank >= 10` o por identificadores de tecnologías; no comprueba población ni infraestructura civil.
- `buildSpaceStation(...)` comprueba desbloqueo y recursos, crea una `SpaceStation` e incrementa `orbitalStations`; no comprueba población.
- `buildTransports(...)` comprueba desbloqueo y recursos, y puede llamar a `SimMilitary.createFleet(...)` para crear una flota.

### 2.3 Sistema militar heredado duplicado

`app/src/main/java/com/example/core/SimEngine.kt`

- `buildInvasionFleet(...)` utiliza `combatFleet` como contador independiente y comprueba rango mínimo 9 y recursos, pero no población.
- La mejora de colonias lunares puede incrementar `combatFleet` y `satellites` directamente, sin crear una entidad de nave en el sistema moderno.
- Esto puede hacer que la interfaz muestre capacidad militar que no corresponde a `WorldState.fleets`.

### 2.4 IA que recibe activos por incremento de contadores

`app/src/main/java/com/example/core/SimCivilization.kt`

- En la progresión de IA, al alcanzar `civRank >= 10`, se incrementan directamente `orbitalStations`, `orbitalDefense` y `combatFleet`.
- No se crean necesariamente las entidades equivalentes (`SpaceStation` / `BattleFleet`) ni se valida una población viva en ese punto.
- La IA militar moderna y la progresión heredada deben utilizar las mismas reglas de elegibilidad.

### 2.5 Progresión tecnológica

`app/src/main/java/com/example/core/SimTechTree.kt`

- Hay nodos con `minCivRank = 0`. No se deben bloquear indiscriminadamente: algunas tecnologías biológicas o pre-civilizatorias pueden pertenecer a etapas tempranas.
- Separar explícitamente investigación biológica/evolutiva, investigación social/científica e investigación industrial/espacial.
- Las tecnologías militares/industriales deben exigir una civilización y una infraestructura adecuadas, no solamente ciencia acumulada.

### 2.6 Pruebas existentes

`app/src/test/java/com/example/SimEngineTest.kt` ya prueba progresión, biología, economía, tecnología, flotas, invasiones, estaciones y serialización. Sin embargo, incluye pruebas de los dos modelos militares. Se añade `ZeroRegressionSimulationTest.kt` como suite de aceptación para el caso crítico de población cero.

## 3. Reglas de elegibilidad que debe implementar el motor

Crear una única autoridad, por ejemplo `SimEligibility`, y utilizarla desde el motor, la IA, las acciones, la interfaz y los eventos.

### 3.1 Regla general

Ningún rango guardado, tecnología heredada, recompensa, evento o contador puede autorizar un activo si la entidad no satisface los requisitos actuales. Un guardado antiguo con `civRank = 10` y población cero debe tratarse como estado inconsistente y no como una civilización operativa.

### 3.2 Capas de elegibilidad

1. **Mundo estéril:** población cero y sin sociedad. Puede evolucionar vida si la simulación biológica lo permite, pero no puede investigar tecnologías industriales, crear estaciones, ejércitos ni flotas.
2. **Vida/evolución:** permite investigación biológica y acciones ecológicas apropiadas; no concede automáticamente investigación civil o militar.
3. **Civilización:** requiere población sapiente/civil funcional, no solo biomasa microbiana. La implementación debe definir una señal de población civil separada si `totalPopulation` mezcla especies microbianas, flora/fauna y población inteligente.
4. **Industrialización:** requiere civilización activa, infraestructura industrial y recursos; habilita astilleros, producción avanzada y tecnologías industriales.
5. **Era espacial:** requiere tecnología espacial, infraestructura de lanzamiento/astillero y mantenimiento económico.
6. **Expansión interestelar:** requiere tecnologías de navegación/propulsión, logística, flotas y capacidad de mantenimiento.

IMPORTANTE: no utilizar un único `totalPopulation > 0` como sustituto definitivo de población sapiente. En este proyecto `totalPopulation` suma todas las especies no extintas, por lo que puede ser positiva en un planeta con solo vida microbiana. Diseñar una métrica explícita, por ejemplo `civilizationPopulation`/`hasSapientSociety`, vinculada a etapas y datos de sociedad. Mientras se migra, la regla conservadora debe impedir acciones industriales/militares si no existe evidencia inequívoca de sociedad funcional.

### 3.3 Requisitos mínimos por acción

- Investigación biológica: etapa/vida compatible, recursos y rama biológica.
- Investigación civil: sociedad funcional y capacidad científica.
- Investigación industrial/espacial: sociedad, etapa mínima, infraestructura y tecnología previa.
- Construir nave: sociedad funcional + etapa mínima de nave + tecnología de nave + astillero/instalación válida + recursos + capacidad de mantenimiento.
- Crear flota: solo como parte de una acción autorizada; `createFleet` no debe ser una puerta pública que permita saltarse los requisitos.
- Construir estación: sociedad funcional + etapa espacial + tecnología/infraestructura + recursos + límite logístico.
- Reclutar ejército: población civil disponible, etapa y estructura de reclutamiento + recursos.
- IA: exactamente los mismos validadores que el jugador. No otorgar `combatFleet`/`orbitalStations` mediante contadores abstractos.

## 4. Fuente única de verdad

- `WorldState.fleets` debe ser la fuente de verdad de las flotas.
- `WorldState.stations` debe ser la fuente de verdad de las estaciones.
- `PlanetData.combatFleet` y `PlanetData.orbitalStations` deben convertirse en campos derivados/transitorios o migrarse fuera del modelo. No pueden utilizarse para crear una segunda realidad militar.
- Recompensas y tecnologías pueden conceder recursos, planos, descuentos o construir entidades reales solo si la acción supera los mismos validadores.
- No crear flotas vacías por efectos secundarios. Si una flota se crea como contenedor al construir la primera nave, debe hacerse después de validar requisitos y costes.

## 5. Motor de simulación de partidas

Construir un harness determinista que utilice el código real Kotlin de `SimEngine`, `SimCivilization`, `SimMilitary`, `SimFrontier` y `SimTechTree`. No escribir un segundo motor Python que imite la lógica: eso podría pasar sus propias pruebas mientras el juego real continúa roto.

### Escenarios obligatorios

A. **Mundo estéril, 0 población, 0 rango** — simular 100, 500 y 1.000 eras. Esperado: cero investigación industrial, cero flotas, cero estaciones, cero ejércitos y cero desbloqueos espaciales.

B. **Guardado corrupto: 0 población, rango 8** — intentar construir corbeta, reclutar ejército, iniciar investigación militar. Esperado: todas las acciones rechazadas; sin gasto de recursos ni mutación de estado.

C. **Guardado corrupto: 0 población, rango 10** — intentar estación, transporte, batería orbital, nave de guerra. Esperado: todo rechazado; sin entidad ni contador.

D. **Vida microbiana, población biológica positiva, sin sociedad** — permitir investigación biológica; impedir investigación civil/industrial/espacial y unidades militares.

E. **Civilización temprana** — puede producir y progresar según su etapa; no debe construir naves/estaciones antes de alcanzar requisitos.

F. **Civilización industrial** — puede investigar industria y crear infraestructura terrestre; no debe tener flota espacial hasta cumplir la etapa/tecnología espacial correspondiente.

G. **Civilización espacial** — puede crear estación/flota únicamente con astillero, tecnología, recursos y mantenimiento.

H. **IA rival** — ejecutar las mismas fases; una IA con población cero o sociedad colapsada no puede generar flotas/estaciones. Una IA válida sí debe progresar y construir de forma equivalente al jugador.

I. **Colapso demográfico** — llevar una civilización de población positiva a cero. Debe detener la producción de activos nuevos, desactivar acciones incompatibles y aplicar mantenimiento/decadencia de activos existentes de forma explícita, no generar nuevos activos.

J. **Carga de guardado antiguo** — cargar estado con rangos, contadores y desbloqueos incompatibles. Ejecutar normalización/migración sin inventar población ni crear activos gratuitos.

### Invariantes comprobadas en cada era

- Ningún recurso, población, salud o progreso puede ser NaN/Infinity o negativo.
- Sin sociedad válida: cero flotas, estaciones, ejércitos y proyectos militares activos nuevos.
- Toda flota pertenece a un propietario válido y contiene al menos una nave/transporte o se elimina.
- Todo activo militar/espacial tiene una fuente de creación registrada.
- Ningún gasto se aplica si una acción falla.
- La IA y el jugador usan las mismas reglas.
- No hay progreso tecnológico por debajo de los requisitos de su rama.
- Un colapso no puede ser revertido silenciosamente por un contador de rango antiguo.

### Telemetría por era

Guardar CSV/JSON con: era, planeta, control (jugador/IA), civRank, población biológica, población civil/sapiente, etapa, ciencia, cuatro recursos, tecnologías activas, investigación activa, naves, flotas, estaciones, ejércitos, eventos, causa de muerte/colapso y acciones rechazadas.

Cada escenario debe informar semilla, duración, resultado, primera era de violación, estado antes/después y traza de acciones. Repetir cada escenario con al menos 20 semillas una vez que la simulación sea determinista por semilla.

## 6. Cambios de arquitectura recomendados

- `SimEligibility.kt`: validadores puros y compartidos por jugador/IA/UI.
- `SimPopulation.kt`: población biológica vs población civil/sapiente; crecimiento, capacidad de carga y colapso.
- `SimEconomy.kt`: los cuatro recursos canónicos (energía, biomasa, minerales, ciencia), producción/consumo/mantenimiento.
- `SimResearch.kt`: ramas y requisitos de investigación.
- `SimMilitary.kt`: única lógica de flotas, naves, ejércitos y combate.
- `SimInfrastructure.kt` o extensión de `SimFrontier.kt`: estaciones, astilleros, colonias y logística.
- `SimTurnEngine.kt`: secuencia única de actualización por era, sin que la UI aplique efectos de simulación.
- `SimMigration.kt`: normalización de guardados antiguos.

Evitar reescribir todo de golpe. Extraer responsabilidades conservando las APIs temporales y migrar por fases con pruebas.

## 7. Secuencia de implementación

1. Añadir pruebas rojas de población cero (esta entrega).
2. Implementar `SimEligibility` y distinguir población biológica de población civil.
3. Aplicar validadores a construcción, investigación, IA, recompensas, eventos y acciones de UI.
4. Retirar creación directa de flotas y contadores militares paralelos.
5. Migrar guardados antiguos de forma segura.
6. Ejecutar escenarios de 100/500/1.000 eras y corregir todas las violaciones.
7. Solo después, balancear economía y progresión.
8. Luego reorganizar interfaz y escalas visuales.

## 8. Condiciones de aceptación

No marcar una fase como terminada porque compile solamente. Debe compilar, pasar la suite previa pertinente y los escenarios nuevos, y entregar el resumen de simulación. Si un escenario falla, informar la primera era de fallo y la traza causal. No silenciar ni borrar pruebas que fallen para obtener un build verde.
