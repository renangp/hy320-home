# Como usar a HY320 Home e personalizar com IA

## Antes de começar

- Feita e testada no HY320 `t950s_be311`, Android 13, 2 GB de RAM, tela 1280×720.
- Outras variantes do HY320 podem ter hardware e firmware diferentes. Confira o modelo antes de instalar.
- Mantenha a tela inicial de fábrica como fallback até testar a tecla Home física e um reinício completo.
- Não compartilhe senhas, códigos, número de série, endereço MAC, IP da sua rede ou qualquer dado pessoal com uma IA ou em público.

## Usando a launcher

1. Abra a HY320 Home como um app comum e confira se relógio, dock e navegação funcionam.
2. O primeiro item do dock é o HDMI. Use as setas do controle para navegar e OK para abrir.
3. Aperte para baixo no dock para abrir a tela cheia **Todos os apps**.
4. Na primeira fileira de apps, aperte para cima — ou use Voltar — para retornar ao dock.
5. As pílulas do topo abrem Entradas, Wi-Fi e Configurações.
6. Clima, música e apps em segundo plano só aparecem quando houver informação para mostrar.
7. Depois de testar como app comum, defina como tela inicial pelo método oficial do aparelho e teste a tecla Home e um reinício.
8. Se algo falhar, volte para a tela inicial de fábrica.

## Personalizando com uma IA

1. Baixe ou clone este repositório.
2. Abra a pasta do projeto na sua ferramenta de IA.
3. Copie o prompt abaixo e troque os trechos entre colchetes.
4. Peça uma mudança por vez: cor, cidade do clima, ordem do dock ou fonte.
5. Revise o relatório de mudanças antes de compilar.
6. Compile, teste primeiro como app comum e só depois defina como tela inicial.

## Prompt pronto para copiar

```text
Você vai personalizar a launcher HY320 Home deste repositório para o meu projetor.

Contexto:
- Aparelho: HY320 t950s_be311, Android 13, 2 GB de RAM, tela 1280x720.
- Código em Java puro, sem Gradle e sem dependências externas.
- A tecla Home deste firmware usa também a categoria HOME.JM; não remova essa categoria do AndroidManifest.xml.
- Mantenha a launcher leve: sem anúncios, sem feed, sem blur pesado e sem serviços desnecessários em segundo plano.

O que eu quero mudar:
- [descreva aqui: por exemplo, cor de fundo, cidade do clima, ordem dos itens do dock ou fonte]

Regras obrigatórias:
1. Não peça nem compartilhe senhas, códigos, número de série, MAC, IP da rede ou dados pessoais.
2. Não desative a launcher de fábrica e não remova o fallback.
3. Não adicione permissões sem explicar antes para que servem.
4. Faça uma mudança por vez e preserve o que já funciona: HDMI primeiro, tela cheia de apps, voltar ao dock e relógio.
5. Antes de entregar, revise todo o conteúdo alterado 3 vezes e compile o projeto.
6. Entregue um relatório com: o que mudou, arquivos alterados, erros encontrados, o que foi corrigido e o que ainda precisa ser testado no aparelho.
7. Não declare que está pronto sem mostrar a prova da compilação e listar os testes que só podem ser feitos no projetor.

Comece lendo o README e o código, confirme o plano em poucas linhas e só depois altere os arquivos.
```

## Exemplos de pedidos para a IA

- "Troque o fundo azul-noite por preto puro, mantendo o dock marinho."
- "Configure o clima para a minha cidade usando latitude e longitude que eu vou informar só no código local."
- "Reordene o dock colocando YouTube antes do HDMI."
- "Troque a fonte do relógio por uma fonte livre com licença incluída no projeto."

## Segurança

- Nunca publique sua chave de assinatura (`keystore`) nem senhas.
- Não instale APK de origem desconhecida.
- Se uma IA sugerir desativar proteções, apagar a Home de fábrica ou compartilhar dados do aparelho, recuse e peça uma alternativa segura.
