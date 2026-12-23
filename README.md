# HY320 Home

Launcher leve e sem anúncios para o projetor **HY320 (`t950s_be311`, Android 13, 2 GB de RAM, 1280×720)**, feita em Java puro, sem dependências e sem Gradle. APK com menos de 1 MB.

![Prévia](docs/gallery/01-azul-noite.svg)

> A imagem acima é a maquete aprovada do visual; na tela real entram os ícones verdadeiros dos apps instalados.

## Recursos

- Fundo azul-noite com brilho, dock marinho sólido e tiles coloridos translúcidos com **ícone real + nome** de cada app
- **HDMI primeiro** no dock (para quem usa stick) e abertura automática do HDMI uma vez a cada inicialização
- Relógio grande em Montserrat Light, saudação e data alinhados na mesma largura
- Clima transparente via [Open-Meteo](https://open-meteo.com/) (gratuito, sem chave), atualizado no máximo 1×/hora — configure sua cidade no código, veja "Personalizar"
- Linha de música e de apps em segundo plano **só aparecem se houver algo tocando/ativo**; sem nada, a tela fica limpa
- **↓** no dock abre a tela cheia "Todos os apps" (5 colunas); **↑** na primeira fileira ou **Voltar** retorna ao dock
- **Casinha duas vezes** abre "Apps em segundo plano": OK abre, segurar OK fecha o app
- Pílulas de vidro no topo: Entradas, Wi-Fi e Configurações
- Atalho de Projeção abre o **menu do fabricante** (caminho normal que funciona), nunca a tela direta que fecha ao mexer no zoom
- Declara a categoria customizada **`android.intent.category.HOME.JM`**, exigida pela tecla Home física deste firmware — sem ela, a tecla cai na FallbackHome
- Sem anúncios, sem telemetria, sem feed online, sem blur pesado: pensado para os 2 GB de RAM

## Instalação

Instale o APK pelo método oficial do fabricante do seu aparelho e abra a HY320 Home como app comum para testar antes de defini-la como tela inicial. Mantenha a Home de fábrica como fallback até testar a tecla Home física e um reinício completo.

### Se o aparelho pedir para escolher a tela inicial a cada reinício

Neste firmware a escolha de Home pode não persistir enquanto as telas iniciais de fábrica continuam ativas concorrendo nas categorias `HOME` e `HOME.JM`. Depois de testar a HY320 Home, a solução comprovada é desativar de forma reversível somente as telas iniciais de fábrica concorrentes (`com.htc.htclauncherhighenglishd08` e `com.jm.jmlauncher`), deixando a HY320 Home como única opção real; a `FallbackHome` do sistema permanece. Para voltar atrás, reative os dois pacotes de fábrica e defina a tela inicial original novamente. Não desinstale pacotes do sistema para isso.

## Permissões e por quê

| Permissão | Uso |
|---|---|
| `INTERNET` | Buscar o clima no Open-Meteo (1×/hora, com cache) |
| `KILL_BACKGROUND_PROCESSES` | Fechar app ao segurar OK na tela de segundo plano |
| `PACKAGE_USAGE_STATS` | Listar apps recentes na tela de segundo plano |
| Acesso a notificações (serviço) | Ler a sessão de mídia para mostrar o que está tocando; não lê nem guarda notificações |

## Compilar

Requer JDK 17 e Android SDK com `platforms;android-33` e `build-tools;33.0.2` em `$ANDROID_HOME` (padrão `~/android-tools`):

```bash
./build.sh
```

O script gera `out/HY320Home-v3.7.apk` assinado com uma chave debug local criada em `out/debug.keystore` (não versionada).

## Personalizar

- **Cidade do clima:** em `MainActivity.java`, ajuste latitude/longitude na URL do Open-Meteo e o nome exibido.
- **Cor do fundo/dock:** gradiente e cor do dock ficam no início de `MainActivity.java`. Outras cores testadas: ![Cores](docs/colors.svg)
- **Ordem do dock:** HDMI, YouTube, Play Store, Projeção e Configurações.

## Compatibilidade

Testado no HY320 `t950s_be311` (Android 13/SDK 33, armeabi-v7a, 1280×720, densidade 213, `low_ram`). Outras variantes HY320 (Android 11/14, outros chips) têm firmware diferente — a categoria `HOME.JM` e os atalhos do fabricante podem não existir nelas. Use por sua conta e risco, mantendo a Home de fábrica como fallback.

## Licença

Código sob licença MIT (veja `LICENSE`). Fonte Montserrat sob SIL Open Font License 1.1 (`assets/fonts/OFL.txt`).

## Galeria

Todas as maquetes e simulações geradas no design estão em [`docs/gallery/`](docs/gallery/README.md).

## Guia passo a passo e prompt para IA

Veja [USO-COM-IA.md](USO-COM-IA.md) para usar a launcher e personalizar com ajuda de IA com segurança.
