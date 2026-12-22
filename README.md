# NetPilot

Aplicación Android nativa para administrar redes Wi-Fi/LAN: descubrir dispositivos, identificarlos
y controlar su acceso mediante reglas aplicadas por el propio router.

- Arquitectura y decisiones: [docs/architecture.md](docs/architecture.md)
- Viabilidad del primer router (Huawei HG8245W5-6T, Claro SV): [docs/research/huawei-hg8245w5-6t.md](docs/research/huawei-hg8245w5-6t.md)

## Requisitos

- JDK 17+ (sirve el JBR de Android Studio)
- Android SDK con plataforma 37
- `local.properties` con `sdk.dir`

## Comandos

```bash
./gradlew :core:domain:test        # pruebas del dominio (JVM)
./gradlew :app:assembleDebug       # APK debug
```
