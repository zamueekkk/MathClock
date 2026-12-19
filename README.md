# Reloj de Álgebra Lineal (widget Android)

Widget de reloj donde cada hora es una expresión de álgebra lineal cuyo resultado es ese número
(det, tr, rango, nulidad, producto punto, norma, distancia, autovalores, producto triple, dim_R(C^k), δ_ij...).
La expresión de cada hora **cambia cada día** y es estable durante todo el día.

## Compilar / Obtener APK Release

### Opción 1: GitHub Actions (recomendado)
1. Ve a la pestaña **Actions** del repositorio.
2. Ejecuta el workflow **Build Release APK** (o espera al push).
3. Descarga el artefacto `MathClock-release` (contiene el APK firmado en modo release).

### Opción 2: Android Studio
1. Abre la carpeta `MathClock` en Android Studio (Koala o más nuevo).
2. Deja que sincronice Gradle (si te pide actualizar AGP/Gradle, acepta).
3. Build > Generate Signed Bundle / APK > APK > release (o Run en dispositivo).
4. Mantén pulsada la pantalla de inicio -> Widgets -> "Reloj de Álgebra" -> configúralo.

## Uso
- Al añadirlo se abre la configuración: estilo, forma, opacidad, tamaño de texto, números, marcas, hora digital, fecha.
- Toca el widget: muestra las respuestas (1-12) durante 8 segundos. Si está en modo números, muestra las expresiones.
- Mantén pulsado el widget -> Reconfigurar (Android 12+) para cambiar el estilo.
- La hora actual se resalta en el color de acento.
- Estilos: Papel, Pizarra, Neón, Victoriano (sangre y negro), Fantasma (fondo transparente).
- Formas: círculo, cuadrado redondeado, hexágono, sin marco.

## Dónde tocar el código
- `Puzzles.kt`: generadores de expresiones (agrega los tuyos y añádelos a la lista `kinds`).
- `ClockStyle.kt`: paletas/temas (`ClockTheme.palette()`).
- `ClockRenderer.kt`: dibujo del reloj (agujas, marcas, formas).
- `MathLayout.kt`: motor que dibuja matrices, paréntesis, barras, subíndices.
- `ClockWidgetProvider.kt`: actualización cada minuto con AlarmManager.

## Notas
- Los widgets no se pueden animar por segundos; se actualiza cada minuto (sin despertar el teléfono con la pantalla apagada).
- En Android 12+ el permiso de alarmas exactas puede no estar concedido; en ese caso el minuto puede retrasarse unos segundos.
- Para el widget transparente elige "Fantasma" o baja la opacidad a 0.
