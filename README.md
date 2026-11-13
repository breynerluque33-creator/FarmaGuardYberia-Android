# FarmaGuard para Android

Asistente de compras seguras en farmacia. Versión para celulares y tablets Android de [FarmaGuardYberia](https://github.com/breynerluque33-creator/FarmaGuardYberia) (versión de computadora).

- **Analizar compra:** detecta medicamentos repetidos con otro nombre, interacciones peligrosas, dosis diaria excesiva y productos que requieren receta.
- **Medicamentos:** catálogo de medicamentos comunes en boticas del Perú, con para qué sirve, cómo se toma y precauciones.
- **Recordatorios:** avisos en el celular a la hora de cada toma, aunque la app esté cerrada.
- Tema claro y oscuro. Funciona sin internet.

## Descargar

**[⬇ Descargar FarmaGuard-Yberia-1.0.0.apk](https://github.com/breynerluque33-creator/FarmaGuardYberia-Android/raw/main/descargas/FarmaGuard-Yberia-1.0.0.apk)** (1.3 MB)

## Cómo instalar

**Requisito:** Android 8.0 o superior (celular o tablet).

1. Descarga el archivo `.apk` desde el enlace de arriba, o recíbelo por WhatsApp.
2. Ábrelo desde la notificación de descarga o desde la app **Archivos**.
3. Si Android muestra *"Por tu seguridad, tu teléfono no puede instalar apps desconocidas"*, toca **Configuración**, activa **Permitir de esta fuente** y vuelve atrás.
4. Toca **Instalar**. Si aparece un aviso de Play Protect, toca **Instalar de todas formas** (sale porque la app no está en la Play Store).
5. Abre **FarmaGuard** y acepta el permiso de **notificaciones** para recibir los recordatorios.

> No funciona en iPhone/iPad: los archivos `.apk` son solo para Android.

## Compilar el proyecto

Abrir la carpeta en Android Studio, o desde la terminal:

```bash
./gradlew assembleDebug
```

Hecho en Kotlin con Jetpack Compose y SQLite.

---

FarmaGuard es una guía de compra informada. No diagnostica ni reemplaza la consulta con un médico o químico farmacéutico.
