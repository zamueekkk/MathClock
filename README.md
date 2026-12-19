# Reloj Matemático (widget Android)

Widget de reloj donde cada hora es una expresión matemática cuyo resultado es ese número (1–12).
La expresión de cada hora **cambia cada día** y es estable durante todo el día.

## Compilar
1. Abre la carpeta `MathClock` en Android Studio (Koala o más nuevo).
2. Deja que sincronice Gradle (si te pide actualizar AGP/Gradle, acepta).
3. Run en tu teléfono (Android 8.0+).
4. Mantén pulsada la pantalla de inicio → Widgets → "Reloj Matemático" → configúralo.

## Tipos de matemáticas (seleccionables y mezclables)
En la configuración puedes activar/desactivar y mezclar:

| Tipo | Ejemplos |
|------|----------|
| **Básicas (aritmética)** | sumas, restas, potencias, raíces, fracciones, porcentajes |
| **Álgebra** | ecuaciones lineales, cuadráticas, sistemas, logaritmos, valor absoluto |
| **Álgebra lineal** | det, tr, rango, nulidad, producto punto, norma, distancia, autovalores… |
| **Cálculo** | derivadas, integrales, límites, sumas, ln/exp |
| **Trigonometría y geometría** | identidades, valores trig, Pitágoras, área, perímetro, ángulos |
| **Física** | cocientes/productos con unidades, energía cinética, ley de Ohm, densidad |
| **Combinatoria y números** | binomiales, factoriales, módulo, mcd, media |

Cada hora elige un tipo al azar entre los activos. Los generadores están en `Puzzles.kt` (`kindsFor`).

## Uso
- Al añadirlo se abre la configuración: estilo, forma, **tipos de matemáticas**, opacidad, tamaño de texto, números, marcas, hora digital, fecha.
- Toca el widget: muestra las respuestas (1–12) durante 8 segundos. Si está en modo números, muestra las expresiones.
- Mantén pulsado el widget → Reconfigurar (Android 12+) para cambiar el estilo o los temas matemáticos.
- La hora actual se resalta en el color de acento.
- Estilos: Papel, Pizarra, Neón, Victoriano (sangre y negro), Fantasma (fondo transparente).
- Formas: círculo, cuadrado redondeado, hexágono, sin marco.

## Dónde tocar el código
- `Puzzles.kt`: generadores de expresiones (agrega los tuyos y añádelos a la lista `kindsFor`).
- `ClockStyle.kt`: paletas/temas (`ClockTheme.palette()`) y lista de `MathTopic`.
- `ClockRenderer.kt`: dibujo del reloj (agujas, marcas, formas).
- `MathLayout.kt`: motor que dibuja matrices, paréntesis, barras, subíndices.
- `ClockWidgetProvider.kt`: actualización cada minuto con AlarmManager.

## Notas
- Los widgets no se pueden animar por segundos; se actualiza cada minuto (sin despertar el teléfono con la pantalla apagada).
- En Android 12+ el permiso de alarmas exactas puede no estar concedido; en ese caso el minuto puede retrasarse unos segundos.
- Para el widget transparente elige "Fantasma" o baja la opacidad a 0.
