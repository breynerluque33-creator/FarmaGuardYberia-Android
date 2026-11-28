# FarmaGuard para Android

Asistente de compras seguras en farmacia. Versión para celulares y tablets Android de [FarmaGuardYberia](https://github.com/breynerluque33-creator/FarmaGuardYberia) (versión de computadora).

- **Analizar:** detecta medicamentos repetidos con otro nombre, interacciones peligrosas, dosis diaria excesiva y productos que requieren receta. Puedes pegar una receta completa y compartir el resultado por WhatsApp.
- **Mi botiquín:** guarda los medicamentos que ya tomas y FarmaGuard los compara con lo que te ofrecen.
- **Medicamentos:** catálogo de más de 200 medicamentos comunes en boticas del Perú y más de 100 marcas, con para qué sirve, cómo se toma y precauciones.
- **Recordatorios:** avisos con un sonido propio de FarmaGuard a la hora de cada toma, aunque la app esté cerrada o el celular se haya reiniciado.
- Letra grande y alto contraste, tema claro y oscuro, botón de emergencia (106 – SAMU). **Funciona sin internet.**

## Novedades de la versión 1.1.0

- **Barra de navegación abajo** con íconos, y cambio de pantalla deslizando el dedo.
- **Sinónimos:** *clorfenamina*, *clorfeniramina* y *maleato de clorfeniramina* dan la misma ficha (también acetaminofén = paracetamol, dipirona = metamizol y muchos más).
- **Más de 100 marcas del Perú.** Las que tienen varios componentes (Dr. Flu, Abubron BR, Comtrex, Tapsin, Midol, Dolomax Plus…) muestran todos sus fármacos.
- **Análisis más preciso** en recetas grandes: una sola alerta por componente repetido, productos con "+" bien reconocidos y menor gravedad para suplementos.
- **Recordatorios rediseñados:** la pantalla muestra solo tu agenda y el botón **+ Nuevo recordatorio**. Selector de hora de Material 3 (reloj o teclado), botones *Desayuno*, *Almuerzo* y *Cena*, frecuencia en palabras ("1 vez al día", "Cada 8 horas", "Con cada comida") y duración con + y −.
- **Tomas junto a las comidas** según el medicamento (antes, durante o después de comer).
- **En la notificación:** botones **Ya la tomé** y **Posponer 10 min**, y un **historial** de tomas cumplidas y olvidadas.
- **Aviso cuando quedan pocos días** de tratamiento.
- **Términos y condiciones y política de privacidad** (Ley N.° 29733) al abrir por primera vez, y **guía de uso**.

## Descargar

**[⬇ Descargar FarmaGuard-Yberia-1.1.0.apk](https://github.com/breynerluque33-creator/FarmaGuardYberia-Android/raw/main/descargas/FarmaGuard-Yberia-1.1.0.apk)** (1.5 MB)

También está en la sección **[Releases](https://github.com/breynerluque33-creator/FarmaGuardYberia-Android/releases)** de este repositorio.

## Cómo instalar

**Requisito:** Android 8.0 o superior (celular o tablet).

1. Descarga el archivo `.apk` desde el enlace de arriba, o recíbelo por WhatsApp.
2. Ábrelo desde la notificación de descarga o desde la app **Archivos**.
3. Si Android muestra *"Por tu seguridad, tu teléfono no puede instalar apps desconocidas"*, toca **Configuración**, activa **Permitir de esta fuente** y vuelve atrás.
4. Toca **Instalar**. Si aparece un aviso de Play Protect, toca **Instalar de todas formas** (sale porque la app no está en la Play Store).
5. Abre **FarmaGuard**, lee y acepta los términos, y permite las **notificaciones** y las **alarmas y recordatorios** para recibir los avisos a la hora exacta.

Si ya tenías la versión 1.0.0, instala encima: tus recordatorios se conservan.

> No funciona en iPhone/iPad: los archivos `.apk` son solo para Android.

## Privacidad

Tus recordatorios, historial y botiquín se guardan solo en tu celular. La app no tiene permiso de internet, no envía datos a ningún servidor y la copia de seguridad en la nube está desactivada. Puedes borrar todo desde el botón **i** → **Borrar todos mis datos**.

## Compilar el proyecto

Abrir la carpeta en Android Studio, o desde la terminal:

```bash
./gradlew testDebugUnitTest assembleDebug
```

Hecho en Kotlin con Jetpack Compose (Material 3) y SQLite.

---

FarmaGuard es una guía de compra informada. No diagnostica ni reemplaza la consulta con un médico o químico farmacéutico.
