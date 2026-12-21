<h1 align="center">PillMate</h1>

<p align="center"><a href="README.md">English</a> · Español</p>

<p align="center">
  <img src="design/social-preview-es.png" width="100%" alt="PillMate: registra lo que tomas, cuando lo tomas. Descubre tu ritmo diario. Sin internet ni cuentas. Código abierto.">
</p>

> Registra cada toma **cuando la necesites** y descubre tu propio ritmo, sin horarios fijos.
>
> **Sin alarmas obligatorias · Sin cuentas · Sin conexión a internet.**

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0 o superior">
  <img src="https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.2">
  <img src="https://img.shields.io/badge/internet-sin%20permiso-0F9D8A" alt="Sin permiso de internet">
  <img src="https://img.shields.io/badge/licencia-GPL--3.0--or--later-blue" alt="Licencia GPL-3.0-or-later">
  <a href="https://github.com/D4vRAM369/PillMate/releases"><img src="https://img.shields.io/github/downloads/D4vRAM369/PillMate/total?label=Descargas%20GitHub&logo=github&logoColor=white&labelColor=000000&color=ffffff" alt="Descargas GitHub"></a>
</p>

<p align="center">
  <a href="https://f-droid.org/packages/com.d4vram.pillmate/"><img src="https://fdroid.gitlab.io/artwork/badge/get-it-on-es.png" height="80" alt="Disponible en F-Droid"></a>
</p>

## Demo

<p align="center">
  <img src="docs/media/pillmate-demo-es.gif" width="800" alt="Demo de PillMate: registro rápido, reloj de 24 horas, historial semanal y estadísticas avanzadas">
</p>

<p align="center"><a href="docs/media/pillmate-demo-es.mp4">Abrir el vídeo en MP4</a></p>

## Capturas de pantalla

<p align="center">
  <img src="screenshots/01-home.png" width="23%" alt="Pantalla principal: accesos rápidos y reloj del día">
  <img src="screenshots/02-historial-dia.png" width="23%" alt="Historial de un día con una toma seleccionada en el reloj">
  <img src="screenshots/03-historial-semana.png" width="23%" alt="Historial de una semana: barras por hora">
  <img src="screenshots/04-estadisticas.png" width="23%" alt="Estadísticas: ritmo de 24 horas y datos calculados">
</p>

<p align="center">
  <img src="docs/media/pillmate-estadisticas-avanzadas-es.png" width="800" alt="Estadísticas avanzadas: resumen del periodo, cantidad y tomas por día con datos de ejemplo">
</p>

<p align="center"><sub>Capturas con datos de ejemplo.</sub></p>

---

**Contenido:** [Qué es](#qué-es) · [Qué hace](#qué-hace) · [Privacidad](#privacidad) · [Lo que no es](#lo-que-no-es) · [Instalar](#instalar) · [Compilar](#compilar) · [Cómo está hecha](#cómo-está-hecha) · [Contribuir](#contribuir) · [Apoyar](#apoyar-el-proyecto) · [Licencia](#licencia)

## Qué es

PillMate es una app Android para medicación **a demanda**: la que tomas cuando la necesitas, no a una hora fija. Apuntas cada toma con un toque y la app te devuelve tu patrón: a qué horas, cuánto y con qué separación.

No es un pastillero de alarmas. Los recordatorios existen, pero son opcionales.

Se apoya en tres ideas, y ninguna es negociable:

1. **Funciona sin internet.** No es que no lo use: no puede usarlo.
2. **Registrar cuesta un toque.** Si apuntar es más lento que no apuntar, nadie apunta.
3. **Describe, no juzga.** Cuenta lo que hay. No puntúa, no fija objetivos, no aconseja.

> **Estado:** `2.1.1`, disponible en [Releases](https://github.com/D4vRAM369/PillMate/releases/latest). Llegará a [F-Droid](https://f-droid.org/packages/com.d4vram.pillmate/) en unos días (allí sigue la 2.1.0 hasta entonces). Si algo falla, abre un *issue*.
>
> Qué cambió en cada versión: [historial de cambios](CHANGELOG-ES.md).

> [!NOTE]
> **¿Por qué PillMate no está en Google Play?**
>
> Fue cancelada en Google Play debido a restricciones y requerimiento obligatorio de DUNS (es decir, código de organización y empresa). A pesar de apelar a su decisión y explicarles que era open-source, sin Internet, sin trackers, anuncios ni ningún tipo de recopilación de datos, son muy estrictos en cuanto a aplicaciones de registro de salud... Obviamente no voy a abrir una Organización u Empresa para distribuir una app open-source que me aporta 0 beneficio económico, es totalmente absurdo.

## Qué hace

### Registrar

- **Un toque.** Cuatro accesos rápidos en la pantalla principal. Pulsación larga para ajustar cantidad u hora. Si te equivocas, *Deshacer*, en los dos diseños.
- **Sin abrir la app.** Un widget de escritorio y una notificación persistente con tus medicamentos habituales.
- **Widget a tu gusto.** Se redimensiona (2×2, una fila o una columna) y se adapta solo. Tres formas, tres densidades y ocho colores.
- **Cualquier cantidad.** Escríbela o usa − y +. Avanzan de 0,25 en 0,25 para medias y cuartas, o de 1 en 1 si desmarcas **Contar decimales** (se recuerda por medicamento).
- **Notas.** De texto en cada toma, y de voz cifradas.
- **Stock opcional.** Actívalo en Ajustes y la app cuenta las unidades que te quedan: cada toma resta y te avisa cuando quedan pocas.
- **Recordatorios opcionales,** con varias horas por medicamento si las necesitas.
- **Archivar.** Los medicamentos que casi no usas salen de Inicio, el widget y los recordatorios sin borrar su historial. Se recuperan desde el icono de archivados en *Meds*.

### Entender

- **Reloj de 24 horas.** Cada toma es un punto con el color de su medicamento. Con un día ves el momento exacto; con una semana o un mes, los puntos se convierten en barras y ves a qué horas se concentran. Toca un punto o una barra para ver qué fue.
- **Tu patrón, en números.** Hora más activa, intervalo habitual entre tomas, medicamento más registrado y día con más tomas. Calculado con aritmética, sin IA.
- **Estadísticas por medicamento.** Cantidad por día (mg, ml, gotas) y número de tomas, con las distintas dosis de un mismo medicamento agrupadas.
- **Historial.** Por día, semana o mes, con búsqueda en las notas.

### Tus datos

- **Copia de seguridad** completa en ZIP (incluye el stock), restaurable. Exportación a **CSV** y a **PDF**.
- **Bloqueo biométrico** opcional.

### Y además

- **Introducción interactiva** al abrir la app por primera vez: páginas cortas que se tocan, no que se leen. Se puede repetir desde Ajustes.
- **Datos de ejemplo para curiosear.** Una instalación nueva empieza con medicamentos y tomas de ejemplo, para que las gráficas no salgan vacías. Se quitan con un toque, o se saltan en la introducción.
- **Dos diseños:** *Ritmo* (el nuevo) y *Clásico*, con tema claro, oscuro y Material You.

## Privacidad

La app **no tiene permiso de internet**. No puede enviar nada a ningún sitio, y hay un test que falla si alguien se lo añade ([`PrivacyContractTest`](app/src/test/java/com/d4vram/pillmate2/ai/PrivacyContractTest.kt)).

- Sin cuentas, sin analítica, sin publicidad, sin servicios de terceros.
- Todo se guarda en el dispositivo. Las copias salen solo cuando tú las exportas.

Permisos que sí pide, y para qué:

| Permiso | Para qué |
|---|---|
| Notificaciones, alarmas exactas, arranque | Recordatorios opcionales y notificación de toma rápida |
| Micrófono | Notas de voz |
| Cámara y fotos | Foto del medicamento |
| Biometría | Bloqueo de la app |

## Lo que no es

PillMate describe lo que registras; **no da consejo médico**. No calcula dosis máximas, no avisa de interacciones y no puntúa tu "adherencia". No es un producto sanitario. Las decisiones sobre tu medicación son tuyas y de quien te la prescribe.

## Instalar

**Con F-Droid (recomendado):** instálala desde [F-Droid](https://f-droid.org/packages/com.d4vram.pillmate/). La app de F-Droid te avisa cuando hay versión nueva.

**O con el APK:**

1. Descarga el APK de la [última versión](https://github.com/D4vRAM369/PillMate/releases/latest).
2. Ábrelo en el móvil. Android te pedirá permiso para instalar apps desde ese origen (el navegador o el gestor de archivos): acéptalo.
3. Abre PillMate. La introducción te enseña lo básico en un minuto.

Requiere Android 8.0 o superior.

**Actualizaciones.** La app no tiene internet, así que no puede avisarte ella misma de versiones nuevas. F-Droid sí; con el APK, mira [Releases](https://github.com/D4vRAM369/PillMate/releases) de vez en cuando o usa [Obtainium](https://github.com/ImranR98/Obtainium), que vigila este repositorio por ti. F-Droid compila la app desde este código y reparte el mismo APK firmado que Releases, así que puedes actualizar desde cualquiera de los dos. Al actualizar, tus datos se conservan.

**Antes de actualizar o cambiar de móvil**, haz una copia de seguridad en Ajustes → Datos.

## Compilar

Necesitas Android Studio (o el SDK de Android) y JDK 17 o superior.

```bash
git clone https://github.com/D4vRAM369/PillMate.git
cd PillMate
./gradlew :app:assembleDebug        # compila
./gradlew :app:testDebugUnitTest    # tests unitarios
./gradlew :app:installDebug         # instala en un dispositivo conectado
```

Si ya usas PillMate en ese dispositivo y solo quieres probar cambios, añade `-Pdev`: la build se instala como **PillMate Dev** (`dev.d4vram.pillmate2`), una app aparte con su propia base de datos, y tus datos reales no se tocan.

```bash
./gradlew :app:installDebug -Pdev
```

Para compilar `release` hace falta un `keystore.properties` en la raíz (no se versiona) con `storeFile`, `storePassword`, `keyAlias` y `keyPassword`.

## Cómo está hecha

Kotlin · Jetpack Compose y Material 3 · Room · DataStore · Glance (widget) · Navigation Compose. Mínimo Android 8.0 (API 26), compilada contra Android 15 (API 35).

Un solo módulo, arquitectura MVVM: pantallas en Compose, `ViewModel` con `StateFlow`, un repositorio y Room debajo.

```
app/src/main/java/com/d4vram/pillmate2/
├── data/            Room (entidades, DAO, migraciones), repositorio, copias y exportación
├── model/           Modelos que usa la interfaz
├── ai/              SmartInsightEngine: el "patrón en números". Aritmética, pese al nombre
├── notifications/   Recordatorios y notificación de toma rápida
├── widget/          Widget de escritorio (Glance)
└── ui/
    ├── screens/     Home, Medicamentos, Historial, Estadísticas, Notas, Ajustes
    ├── timeline/    Reloj de 24 horas
    ├── onboarding/  Introducción
    └── theme/       Temas, diseños y preferencias
```

El esquema de la base de datos se exporta a [`app/schemas/`](app/schemas) para poder comprobar las migraciones.

## Contribuir

Los *issues* con fallos o ideas son bienvenidos. Antes de proponer una función, ten en cuenta los tres principios de arriba y uno más: la app no usa IA.

Si envías cambios: que `./gradlew :app:testDebugUnitTest` pase, y nada de datos de medicación reales en ejemplos, capturas ni tests.

## Apoyar el proyecto

PillMate es gratis, sin anuncios ni compras. Si te resulta útil y quieres invitarme a un café:

<a href="https://www.buymeacoffee.com/D4vRAM369"><img src="https://img.shields.io/badge/Buy%20Me%20a%20Coffee-FFDD00?logo=buymeacoffee&logoColor=black" alt="Buy Me a Coffee"></a>

## Licencia

Copyright © 2025-2026 D4vRAM369

PillMate es software libre: puedes redistribuirlo y modificarlo bajo los términos de la [GNU General Public License, versión 3](LICENSE) o, si lo prefieres, cualquier versión posterior. Se distribuye con la esperanza de que sea útil, pero **sin ninguna garantía**.

En corto: puedes usarla, estudiarla, cambiarla y compartirla. Si distribuyes una versión modificada, tiene que seguir siendo libre y bajo esta misma licencia.
