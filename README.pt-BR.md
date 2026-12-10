<p align="right"><a href="README.md">English</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.es.md">Español</a> · <a href="README.it.md">Italiano</a> · Português (Brasil) · <a href="README.ru.md">Русский</a> · <a href="README.zh-CN.md">简体中文</a></p>

<div align="center">

<img src="android/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120" alt="Ícone do GRamDiskπ">

# GRamDiskπ

Fork focado em segurança e privacidade para **macOS (Apple Silicon), Windows (x64) e Linux (x86_64)** do [TeleDrive](https://github.com/Mahmud0808/TeleDrive) — faça backup e navegue pelos seus arquivos usando um canal privado do Telegram como armazenamento.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#requisitos)
[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#requisitos)
[![Linux](https://img.shields.io/badge/Linux-x86__64-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#requisitos)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon-111111?style=for-the-badge&logo=apple&logoColor=white)](#requisitos)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/chicoIA/GRamDiskPi?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/chicoIA/GRamDiskPi/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/chicoIA/GRamDiskPi/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/chicoIA/GRamDiskPi/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](LICENSE)
<br><br>
<a href="#apoie-via-pix"><img src="https://img.shields.io/badge/☕_Pague_um_café_via_Pix-32BCAD?style=for-the-badge" alt="Apoie via Pix" /></a>
</div>

---

## Conteúdo

- [Sobre](#sobre) · [Melhorias de segurança no GRamDiskπ](#melhorias-de-segurança-no-gramdiskπ) · [Recursos](#recursos) · [Capturas de tela](#capturas-de-tela)
- **Instalação**: [Windows](#windows) · [Linux (x86_64)](#linux-x86_64) · [macOS (Apple Silicon)](#macos-apple-silicon) · [Android](#android)
- [Requisitos](#requisitos) · [Primeiros passos](#primeiros-passos) · [Empacotando o app para desktop](#empacotando-o-app-para-desktop)
- [Trazendo arquivos existentes](#trazendo-arquivos-existentes) · [Bom saber](#bom-saber)
- [Arquitetura](#arquitetura) · [Modelo de segurança](#modelo-de-segurança) · [Testes](#testes)
- [Contribuindo](#contribuindo) · [Apoie via Pix](#apoie-via-pix) · [Licença](#licença)

---

## Sobre

O GRamDiskπ é um fork endurecido do [Mahmud0808/TeleDrive](https://github.com/Mahmud0808/TeleDrive),
com foco em **macOS (Apple Silicon)**, **Windows (x64)** e **Linux (x86_64)**,
mantendo compatibilidade total de canal no Telegram (`#teledrive-storage` e prefixo
de canal `TeleDrive`) com o app Android original.

Ele guarda seus arquivos em um canal privado do Telegram na sua própria conta.
Não há servidor intermediário nem conta para criar fora do Telegram. O app
mantém um índice local para que a navegação e a busca continuem rápidas e
funcionem offline.

Uma única base de código com Compose Multiplatform gera o app Android e os apps
desktop para Windows, Linux x86_64 e macOS. Eles compartilham o mecanismo de
armazenamento, a criptografia, as transferências e toda a camada de UI, e todos
navegam pelo mesmo drive.

## Melhorias de segurança no GRamDiskπ

Em relação ao TeleDrive original, o GRamDiskπ adiciona as seguintes melhorias de segurança e privacidade:

- **Chave mestra no Keychain do macOS (`MacKeychainCredentialCipher`)**: substitui o arquivo `master.key` em disco no macOS por uma chave mestra AES-256-GCM armazenada nativamente no Keychain de Login do macOS via JNA (`Security.framework` / `CoreFoundation`), com `kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly` (não sincroniza com o iCloud Keychain e é removida automaticamente no logout via `ResettableCredentialCipher`).
- **Windows DPAPI endurecido (`DpapiCredentialCipher`)**: sela as chaves encapsuladas e credenciais locais via DPAPI vinculado ao usuário do Windows com entropia exclusiva do aplicativo (`com.gramdisk.pi.dpapi.v1`) e flag `CRYPTPROTECT_UI_FORBIDDEN`, impedindo que outros aplicativos da mesma conta decifrem os segredos do GRamDiskPi.
- **Keyring Secret Service no Linux (`LinuxCredentialCipher` / `SecretToolKeychainStore`)**: guarda a chave mestra AES-256-GCM no GNOME Keyring, KWallet ou KeePassXC via `secret-tool` (enviando o segredo via stdin, nunca em argumentos de linha de comando, e removendo-o no logout via `ResettableCredentialCipher`), com fallback automático para `master.key` em modo `0600` em ambientes headless ou mínimos.
- **Permissões POSIX exclusivas do dono (`0700` / `0600`)**: aplica `rwx------` nos diretórios isolados do app (`~/Library/Application Support/GRamDiskPi` no macOS, `~/.local/share/GRamDiskPi` no Linux, `files/`, `cache/`, `keys/`) e `rw-------` nos arquivos de chaves encapsuladas (bem como no fallback `master.key` no Linux).
- **Streaming local autenticado com RFC 9562 UUID v7**: o `MediaStreamServer` do desktop (escutando estritamente em `127.0.0.1`) passa a exigir um token UUID v7 por stream validado em tempo constante (`MessageDigest.isEqual`), restringe requisições a `GET`/`HEAD` e omite o token dos logs. O `LocalStreamServer` e os geradores de ID na JVM também usam `UuidV7` com `SecureRandom`.
- **Credenciais de proxy cifradas em repouso**: o `ProxyRepositoryImpl` cifra senhas de proxy e secrets MTProto (prefixo `enc1:` via `CredentialCipher`) antes de salvar no banco SQLite/Room local (mantendo compatibilidade de leitura com registros antigos em texto claro).
- **Padrões de privacidade e zero polling de updates upstream**: `encryptFiles = true` (E2EE ativada por padrão), `linkPreviews = false` (evita enviar URLs salvas para o `GetLinkPreview` do Telegram) e `updateCheckEnabled = false` com `UpdateChecker` desabilitado por padrão (`releasesUrl = null`), eliminando requisições HTTP automáticas ao repositório upstream.
- **Integridade da cadeia de build (verificação SHA-256)**: o `desktop/build.gradle.kts` valida o hash SHA-256 oficial dos binários do VLC `3.0.21` (`arm64.dmg` e `win64.zip`) antes de desempacotar, e o job de AppImage no GitHub Actions valida o SHA-256 do `appimagetool` e do `linuxdeploy` antes do empacotamento.
- **Compatibilidade com o Android preservada**: mantém o marcador `#teledrive-storage`, o prefixo `TeleDrive`, `teledrive.folders.json` e `teledrive.keybackup` para que os mesmos arquivos possam ser acessados pelo app Android original.

## Recursos

- **Backup automático**: as pastas escolhidas são enviadas sozinhas, com agendamentos e padrões de exclusão, além de regras de Wi-Fi e de carregamento no Android
- **Sem limite de tamanho de arquivo**: um vídeo de 20 GB é um único arquivo no app, seja qual for o limite do Telegram por mensagem
- **Criptografia**: AES-256-GCM opcional para o conteúdo dos arquivos, nomes, legendas e a árvore de pastas
- **Gerenciamento de arquivos**: pastas, favoritos, itens ocultos e arquivados, lixeira e ações em massa
- **Streaming**: vídeo e áudio tocam direto do Telegram com busca por posição, inclusive arquivos criptografados
- **Pré-visualizações**: imagens, texto e conteúdo de ZIP abrem na hora, e PDFs também no Android
- **Vários drives**: canais separados para pessoal, trabalho ou fotos em uma só conta
- **Compartilhamento**: os arquivos chegam pela folha de compartilhamento do Android, e bytes idênticos nunca são enviados duas vezes
- **Transferências**: fila paralela com pausa e retomada que sobrevive a reinicializações
- **Recuperação**: reinstale, entre, digite sua frase de recuperação e o drive inteiro volta
- **Segurança do dispositivo**: bloqueio do app por biometria, bloqueio de capturas de tela e um cache local criptografado

## Capturas de tela

<div align="center">
<img src=".github/screenshots/1.png" width="24%" alt="Início"> <img src=".github/screenshots/2.png" width="24%" alt="Arquivos"> <img src=".github/screenshots/3.png" width="24%" alt="Galeria"> <img src=".github/screenshots/4.png" width="24%" alt="Configurações">
</div>

## Instalação

### Windows

Baixe `GRamDiskPi-<version>.msi` e `SHA256SUMS.txt` na
[página de releases](../../releases) (compilados e validados automaticamente via
GitHub Actions em `windows-latest`). Antes de instalar, você pode conferir o
hash do instalador no PowerShell:

```powershell
Get-FileHash .\GRamDiskPi-<version>.msi -Algorithm SHA256
```

Execute o instalador `.msi`. Como o instalador não é assinado com um certificado
comercial Authenticode, o Windows Defender SmartScreen pode exibir um aviso na
primeira execução — clique em **Mais informações** → **Executar assim mesmo** se
confiar na build verificada deste repositório.

- **Instalação por usuário:** não pede permissão de administrador, usa um
  `upgradeUuid` próprio (não conflita com uma instalação existente do
  TeleDrive), cria atalhos no menu Iniciar (`GRamDiskPi`) e na área de trabalho,
  e pode ser desinstalado pelas Configurações do Windows.
- **Caminhos e inicialização:** dados de sessão, índice local e chaves
  protegidas via DPAPI ficam em `%APPDATA%\GRamDiskPi`; os downloads padrão vão
  para `Downloads\GRamDiskPi`; a inicialização automática opcional registra a
  chave `HKCU\Software\Microsoft\Windows\CurrentVersion\Run` (`GRamDiskPi`).
- **Custódia de chaves (`DpapiCredentialCipher`):** as chaves locais e segredos
  de API/proxy são selados com o DPAPI do Windows vinculado ao usuário conectado,
  acrescido de entropia exclusiva do app (`com.gramdisk.pi.dpapi.v1`) e flag
  `CRYPTPROTECT_UI_FORBIDDEN`.
- **Reprodução de mídia:** inclui o `vlc-3.0.21-win64.zip` (validado contra o
  SHA-256 oficial `a0b7ec02b50adf6417eed014fb8df50af39690505a4225b85b3dc2ed17d14843`
  durante o build) e faz streaming local em `127.0.0.1` com token RFC 9562
  UUID v7 por stream.
- **Compilação local no Windows:** requer JDK 17/21 e WiX Toolset (`./gradlew :desktop:packageMsi`).

### Linux (x86_64)

Baixe `GRamDiskPi-<version>-x86_64.AppImage` ou `gramdiskpi_<version>_amd64.deb`
junto com `SHA256SUMS.txt` na [página de releases](../../releases) (compilados e
validados automaticamente via GitHub Actions no Ubuntu). Antes de instalar,
confira o hash do pacote:

```bash
sha256sum -c SHA256SUMS.txt --ignore-missing
```

**AppImage** (a maioria das distros de 2022 em diante — base glibc do Ubuntu 22.04+)

1. Baixe `GRamDiskPi-<version>-x86_64.AppImage`.
2. Torne-o executável: clique com o botão direito → **Propriedades** → **Permitir
   execução do arquivo como programa**, ou `chmod +x GRamDiskPi-<version>-x86_64.AppImage`.
3. Dê um clique duplo nele ou execute `./GRamDiskPi-<version>-x86_64.AppImage`.

**.deb** (Ubuntu 24.04, Debian 13 ou mais recentes)

```bash
sudo apt install ./gramdiskpi_<version>_amd64.deb
```

Depois, abra o **GRamDiskπ** pelo menu de aplicativos (ou execute
`/opt/gramdiskpi/bin/GRamDiskPi`).

- **Caminhos e inicialização:** dados de sessão e índice local ficam em
  `~/.local/share/GRamDiskPi` (com permissões `0700`); os downloads padrão vão
  para `~/Downloads/GRamDiskPi`; a inicialização automática opcional cria
  `~/.config/autostart/gramdiskpi.desktop`.
- **Custódia de chaves (`LinuxCredentialCipher`):** armazena a chave mestra
  AES-256-GCM no keyring Secret Service do seu desktop (`libsecret` /
  `secret-tool`, instalado automaticamente pelo `.deb`) enviando o segredo via
  stdin para não expô-lo em argumentos de processo, com fallback automático para
  `master.key` (`0600`) em ambientes headless ou mínimos.
- **Reprodução de mídia:** o AppImage inclui o libVLC com RPATH ajustado via
  `patchelf` e os plugins necessários; o pacote `.deb` declara `libvlc5`,
  `vlc-plugin-base`, `vlc-plugin-video-output` e `libsecret-tools` como
  dependências de sistema.

### macOS (Apple Silicon)

Baixe `GRamDiskπ-<version>.dmg` na [página de releases](../../releases) (ou gere
localmente com `./gradlew :desktop:packageDmg`), abra-o e arraste o GRamDiskπ
para Aplicativos. A build é só para Apple Silicon, porque a biblioteca nativa do
Telegram utilizada não tem versão para Mac Intel.

O app não é assinado com um Apple Developer ID, então o Gatekeeper o bloqueia na
primeira execução. Remova a marca de quarentena uma vez e, a partir daí, ele abre
normalmente:

```bash
xattr -dr com.apple.quarantine /Applications/GRamDiskπ.app
```

Sua sessão e seus dados locais ficam em `~/Library/Application Support/GRamDiskPi`
(com permissões `0700` exclusivas do usuário), enquanto a chave mestra de
encapsulamento fica protegida no **Keychain de Login do macOS** (`com.gramdisk.pi.master-key`).

A pré-visualização de mídia funciona de fábrica. Assim como na build do Windows,
o app traz sua própria cópia do libVLC, então não há mais nada para instalar. Se
ela algum dia falhar ao carregar, um VLC em `/Applications` é usado no lugar e,
se também não houver, o app ainda abre, navega, envia e baixa, e a
pré-visualização passa a abrir o arquivo no seu aplicativo padrão.

### Android

Pegue um APK na [página de releases](../../releases). As builds são divididas por
arquitetura de CPU, então escolha a que corresponde ao seu dispositivo:

| APK | Use quando |
| --- | --- |
| `TeleDrive-<version>-arm64-v8a-release.apk` | Quase todo celular dos últimos anos |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | Dispositivos de 32 bits mais antigos |
| `TeleDrive-<version>-x86_64-release.apk` | Emuladores de 64 bits e Chromebooks x86 |
| `TeleDrive-<version>-x86-release.apk` | x86 de 32 bits, raro fora de emuladores antigos |
| `TeleDrive-<version>-universal-release.apk` | Você não tem certeza, ou vai instalar manualmente em algo incomum |

O universal traz todas as arquiteturas de uma vez, então prefira uma build
específica, a menos que precise da alternativa. A maior parte desse tamanho é o
TDLib, a biblioteca oficial do Telegram na qual o app é construído.

## Requisitos

- Android 8.0 (API 26) ou mais recente, Windows 10+ de 64 bits, Linux x86_64, ou
  macOS em Apple Silicon
- Uma conta do Telegram
- Suas próprias credenciais da API do Telegram, gratuitas em
  [my.telegram.org](https://my.telegram.org) em *API development tools*

Para obter as credenciais: entre em [my.telegram.org](https://my.telegram.org),
abra *API development tools* e preencha um nome de app e um nome curto. Qualquer
coisa razoável serve, e a plataforma e a descrição não importam. A página então
mostra um **api_id** e um **api_hash**, que é o que o TeleDrive pede na primeira
execução.

Você digita o ID e o hash da API na hora e eles ficam armazenados criptografados
no dispositivo. Nunca são embutidos no app, gravados em logs ou enviados a lugar
nenhum além do Telegram. Como são seus e não compartilhados, seu uso nunca é
agrupado com o de mais ninguém, e um limite de requisições aplicado a outra
pessoa não afeta você.

## Primeiros passos

```bash
git clone https://github.com/chicoIA/GRamDiskPi.git
cd GRamDiskPi
./gradlew :android:installDebug  # Android
./gradlew :desktop:run           # Windows, Linux and macOS desktop
```

Depois, no app:

1. Digite seu ID e hash da API.
2. Entre, pelo número de telefone e código de login, ou escolhendo **Entrar com
   código QR**. Se o Telegram estiver instalado no mesmo dispositivo, a etapa do
   QR oferece o botão **Confirmar no Telegram**, então não é preciso escanear
   nada.
3. Escolha as pastas para backup.
4. A criptografia ponta a ponta (**Criptografar arquivos**) já vem ativada por
   padrão no GRamDiskπ — crie uma frase de recuperação nas Configurações antes de
   enviar arquivos sensíveis.

As bibliotecas nativas do TDLib vêm pré-compiladas em todas as plataformas: o
AAR de [`tdlibx/td`](https://github.com/tdlibx/td) via JitPack no Android e o
[tdlight](https://github.com/tdlight-team/tdlight-java) no desktop (Windows,
Linux e macOS Apple Silicon), então nenhuma toolchain nativa é necessária. A
build escolhe a nativa que corresponde ao host, então um pacote nunca carrega um
conjunto sem uso.

### Empacotando o app para desktop

O jpackage faz o empacotamento, e o runtime do Android Studio não o inclui.
Aponte a build para um JDK completo com uma propriedade `desktopJavaHome` no seu
`~/.gradle/gradle.properties` global e, então:

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser` gera `desktop/build/deb/gramdiskpi_<version>_amd64.deb`. Ele
embute um runtime JVM via jlink e declara suas dependências do Debian (`libvlc5`,
`vlc-plugin-base`, `vlc-plugin-video-output`, `libsecret-tools`, etc.), então
os usuários finais só precisam de `sudo apt install ./gramdiskpi_<version>_amd64.deb`.
O libVLC não vai embutido no `.deb`; ele é puxado como dependência do pacote.

`packageAppImage` gera
`desktop/build/appimage/GRamDiskPi-<version>-x86_64.AppImage` a partir da mesma
pasta do app e empacota o libVLC instalado na máquina de build junto com as
bibliotecas que seus plugins precisam. Ele executa
[`desktop/packaging/linux/build-appimage.sh`](desktop/packaging/linux/build-appimage.sh),
que precisa de `patchelf`, `desktop-file-utils`, dos pacotes `libvlc5`,
`libvlccore9`, `vlc-plugin-base` e `vlc-plugin-video-output`,
[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy) e
[appimagetool](https://github.com/AppImage/appimagetool). Coloque os dois
últimos no `PATH`, ou passe `-Plinuxdeploy=/path/to/linuxdeploy` e
`-Pappimagetool=/path/to/appimagetool`. Faça a build na distro mais antiga que
você quer suportar, já que as bibliotecas incluídas definem a glibc mínima; as
builds de release usam Ubuntu 22.04.

## Trazendo arquivos existentes

Já tem arquivos em um canal, um grupo ou nas Mensagens salvas? Encaminhe-os para
o drive que o TeleDrive criou e eles aparecem no app após a próxima
sincronização. O encaminhamento acontece nos servidores do Telegram, então nada
é baixado nem enviado de novo, e arquivos de qualquer tamanho chegam em
segundos.

Selecione as mensagens no app do Telegram, encaminhe-as para o seu canal do
TeleDrive e depois puxe para atualizar no TeleDrive.

O que esperar dos arquivos encaminhados:

- Só as mensagens enviadas **como documentos** são aproveitadas. Uma foto ou
  vídeo enviado do jeito normal foi comprimido pelo Telegram em uma mensagem de
  mídia, e essas são ignoradas. Encaminhe a versão original do arquivo.
- **As legendas são substituídas.** O TeleDrive guarda o nome, a pasta e os
  marcadores de cada arquivo na legenda, então a primeira renomeação, movimentação
  ou ida para a lixeira sobrescreve o texto que a mensagem tinha.
- **Nenhum checksum é registrado**, já que o arquivo nunca é lido localmente. A
  detecção de duplicatas não consegue casar arquivos encaminhados, então enviar o
  mesmo arquivo depois cria uma segunda cópia.
- Os arquivos caem na raiz do drive e ficam sem criptografia, porque já estavam
  armazenados assim. Depois, mova-os para pastas no app.

## Arquitetura

Kotlin Multiplatform com Clean Architecture e MVVM. A regra de dependência é
`presentation -> domain <- data`, com `core` compartilhado pelos dois lados.
Nenhum tipo do TDLib sai de `core/telegram`. Quase tudo fica no código comum;
cada plataforma contribui apenas com o que a outra não pode compartilhar, como
workers, o Keystore, o DPAPI ou o armazenamento de chaves de arquivo do desktop,
e os shells do app.

```text
shared/               # KMP: storage engine, crypto, sync, transfers
├── commonMain/           # core, data, domain
├── jvmCommonMain/        # JVM pieces both apps use
├── androidMain/          # Android logging, MIME types and APK icons
└── desktopMain/          # tdlight client
ui/                   # KMP: every screen, theme and string resource
├── commonMain/           # compose resources
└── jvmCommonMain/        # the entire presentation layer
android/              # Android shell: Keystore, MediaStore, workers, media3 player
desktop/              # Desktop shell: window, tray, ciphers, schedulers, packaging
```

Stack: Kotlin Multiplatform, Coroutines, Compose Multiplatform, Material 3
Expressive, Koin, Room KMP, DataStore, WorkManager, Paging 3, Media3, Coil,
TDLib e tdlight.

## Modelo de segurança

| Camada | O que é protegido |
| --- | --- |
| No dispositivo | Bancos de dados Room e TDLib, credenciais da API e segredos de proxy (`enc1:` no Room) selados com uma chave aleatória encapsulada pela plataforma (Keychain do macOS, Windows DPAPI endurecido com entropia do app + `CRYPTPROTECT_UI_FORBIDDEN`, Secret Service no Linux via `secret-tool` com fallback local `0600`, ou Android Keystore). Diretórios e arquivos de chaves encapsuladas usam permissões POSIX `0700`/`0600`. |
| Streaming local | O `MediaStreamServer` e o `LocalStreamServer` vinculam-se apenas a `127.0.0.1` e exigem token RFC 9562 UUID v7 por stream validado em tempo constante. |
| No Telegram | **E2EE ativada por padrão**: o canal guarda apenas bytes selados com AES-256-GCM, nomes de arquivo aleatórios, legendas criptografadas e uma árvore de pastas criptografada. Prévias de links e checagem automática de updates vêm desativadas por padrão. |
| Custódia das chaves | As chaves de conteúdo são aleatórias, encapsuladas pela chave mestra da plataforma e nunca saem do dispositivo sem encapsulamento. O logout limpa/zera as chaves no Keychain do macOS, no Secret Service do Linux (`secret-tool clear`) e nos arquivos locais de chave. |
| Recuperação | A chave de conteúdo tem backup no seu canal, selada com sua frase de recuperação (PBKDF2, 310 mil iterações). Restaurá-la em um novo dispositivo desbloqueia tudo. |

Quem lê o canal sem a sua chave descobre apenas a quantidade de arquivos, os
tamanhos e os horários. A frase de recuperação não tem como ser redefinida, e é
esse o objetivo, então defina uma dica ao criá-la e não coloque a frase dentro
da dica.

## Bom saber

- Um arquivo acima do limite por arquivo do Telegram é guardado como várias
  mensagens, então abri-lo no app do Telegram mostra as partes em vez do arquivo
  inteiro. Só o TeleDrive o junta de novo.
- O streaming autentica os quadros que toca, não o arquivo inteiro. O download
  verifica tudo, então use-o quando a integridade importar mais do que começar
  rápido.
- O Telegram não consegue renomear um documento dentro de uma mensagem enviada,
  então uma renomeação atualiza o manifesto na legenda, que é o que uma
  reconstrução lê.
- O TDLib não consegue retomar um envio único, então pausar um que cabe em uma
  mensagem o reinicia. Um envio dividido retoma na última parte concluída, e os
  downloads sempre retomam.

## Testes

```bash
./gradlew :shared:desktopTest :desktop:test    # Criptografia, Keychain (macOS), DPAPI (Windows), Secret Service (Linux), UUID v7, token de stream, proxy cifrado, sync e DI
./gradlew :desktop:packageDmg                  # Valida SHA-256 do VLC arm64 e gera o .dmg arm64 para macOS
./gradlew :desktop:packageMsi                  # Valida SHA-256 do VLC win64 e gera o .msi x64 para Windows (no Windows com WiX)
./gradlew :desktop:packageDebUser              # Gera o .deb x86_64 para Linux com dependências libsecret-tools e VLC (no Linux)
./gradlew :desktop:packageAppImage             # Gera o AppImage x86_64 para Linux com libVLC embutido (no Linux)
./gradlew testDebugUnitTest                    # Construção de queries Android e grafo de DI
./gradlew connectedDebugAndroidTest            # Comportamento do Room DAO em dispositivo
```

Os testes específicos de plataforma (`MacKeychainCredentialCipherTest` no macOS,
`DpapiCredentialCipherTest` no Windows e `LinuxCredentialCipherTest` para Secret
Service + fallback `0600` no Linux) cobrem os fluxos de custódia de cada sistema.

## Contribuindo

Issues e pull requests são bem-vindos. Mantenha a regra de dependência intacta,
siga o estilo do código ao redor e adicione testes para mudanças nos pacotes
domain ou crypto de `shared/`.

## Apoie via Pix

Se o **GRamDiskπ** for útil para você e quiser pagar um café via **Pix**:

1. Abra o aplicativo do seu banco e acesse **Pix → Transferir / Pagar com chave Pix**.
2. Informe uma das chaves Pix abaixo:
   - **Telefone:** `94991338410`
   - **E-mail:** `f.cleyson.braz@gmail.com`
3. Digite o valor desejado e confirme a transferência. Muito obrigado pelo apoio!

## Licença

[Apache License 2.0](LICENSE) — fork de [Mahmud0808/TeleDrive](https://github.com/Mahmud0808/TeleDrive).

O TDLib é BSL-1.0. O wrapper Android pré-compilado (`tdlibx/td`) é Apache-2.0.

---

<div align="center">
<sub>O GRamDiskπ é um fork independente do TeleDrive, sem afiliação ou endosso do Telegram.</sub>
</div>
