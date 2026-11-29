# Copiloto do Entregador — MVP (Fase 1)

App Android que lê as ofertas de corrida dos apps de entrega, calcula se valem a pena,
**avisa por voz** e organiza a rota (próxima parada) depois que você aceita.
Modo **assistido**: o Copiloto só lê a tela; quem toca em "Aceitar" é sempre o entregador.

## O que já funciona

| Parte | Onde está | Situação |
| --- | --- | --- |
| Motor de decisão (filtros, ganho real por km, nota 0–100) | `core/.../MotorDeDecisao.kt` | Pronto, com testes |
| Organizador de rota (coletar antes ou entregar antes) | `core/.../OrganizadorDeRota.kt` | Pronto, com testes |
| Leitor de texto (R$, km, metros, endereços) | `core/.../LeitorDeTexto.kt` | Pronto, com testes |
| Leitor de tela (Acessibilidade, só leitura) | `app/.../servicos/LeitorDeTelaService.kt` | Pronto |
| Modo captura (grava o texto das telas) | `app/.../Capturas.kt` | Pronto |
| Voz: fala as ofertas e ouve "aceitei", "coletado", "entregue", "próxima", "quanto fiz" | `app/.../Voz.kt` | Pronto |
| GPS, chegada automática na parada (~60 m) | `app/.../servicos/TurnoService.kt` | Pronto |
| Telas: início, regras, modo direção, capturas, resumo do dia | `app/.../ui/` | Pronto |
| Resumo do dia e histórico de decisões (ganho por app, km pelo GPS, R$/km, R$/hora) | `core/.../Historico.kt`, `app/.../ui/TelaResumo.kt` | Pronto, com testes |
| Turno salvo no celular (pedidos e rota sobrevivem se o Android fechar o app) | `app/.../PersistenciaDoTurno.kt` | Pronto |
| Distâncias por ruas reais (OpenRouteService, com reserva em linha reta) | `core/.../Distancias.kt`, `app/.../OpenRouteService.kt` | Pronto, com testes |
| Pausa por voz ("vou almoçar" / "voltei") | `app/.../Turno.kt` | Pronto |
| Modo demonstração (ofertas falsas + carro simulado) | `core/.../Simulacao.kt`, `app/.../Demonstracao.kt` | Pronto, com testes |
| Testar o leitor numa tela capturada | `app/.../ui/TelaCapturas.kt` | Pronto |
| Testes + APK na nuvem a cada envio | `.github/workflows/android.yml` | Pronto |
| Adaptador específico de cada app (Lalamove, iFood...) | `app/.../adaptadores/` | **Falta**: precisa das capturas reais |

## Como rodar

1. Instale o [Android Studio](https://developer.android.com/studio) (versão Ladybug ou mais nova).
2. `File > Open` e escolha a pasta `copiloto-entregador`. Espere o Gradle sincronizar (baixa as dependências na primeira vez).
3. Rode os testes do núcleo: clique com o botão direito em `core/src/test` > **Run Tests**
   (ou no terminal: `./gradlew :core:test`). Devem passar 21 testes.
4. Ligue um celular Android (8.0 ou mais novo) com a **depuração USB** ativada e clique em **Run ▶**.

> Este projeto foi escrito e o núcleo foi testado fora do Android Studio. A parte Android
> ainda não foi compilada; se o Android Studio apontar algum erro na primeira compilação,
> copie a mensagem e mande para eu corrigir.

## Gerar o APK sem Android Studio (GitHub Actions)

1. Crie um repositório no GitHub (pode ser privado) e envie esta pasta:
   ```
   git init && git add . && git commit -m "Copiloto do Entregador"
   git branch -M main
   git remote add origin https://github.com/SEU-USUARIO/copiloto-entregador.git
   git push -u origin main
   ```
2. Abra a aba **Actions** do repositório. A execução "Testes e APK" roda sozinha (~5 min).
3. Verde = compilou e os testes passaram. Em **Artifacts**, baixe `copiloto-debug-apk`,
   descompacte e instale o `app-debug.apk` no celular (permita "instalar apps desconhecidos").
4. Vermelho = abra o passo que falhou, copie o erro e me mande.

## Testar sem estar trabalhando (modo demonstração)

Na tela inicial, ligue **Modo demonstração** e toque em **COMEÇAR DEMONSTRAÇÃO**
(não precisa ativar o leitor nem escolher apps; só dar as permissões).

- A cada ~40 s chega uma oferta falsa ("Demo iFood", "Demo Lalamove"...), umas boas, outras ruins.
- Diga **"aceitei"** nas que valem a pena: o app monta a rota e um carro simulado anda até a
  próxima parada (50 m a cada 2 s). Ao chegar, ele pergunta "coletado?" ou "entregue?".
- Ao ficar offline, aparece o **resumo da demonstração**. Nada disso entra nos números reais do dia.

## Como usar (primeiro dia)

1. Abra o Copiloto > **Ativar leitor de ofertas** > leia o aviso > ative
   "Copiloto — leitor de ofertas" nas configurações de Acessibilidade.
2. **Dar permissões**: localização, microfone e notificações.
3. Marque os apps de entrega em que vai trabalhar.
4. **Regiões e preço mínimo por km**: ajuste os valores (padrão: 2 reais por km, custo do veículo 0,60 por km).
5. **FICAR ONLINE**. Deixe o Copiloto na tela de direção ou use os apps de entrega normalmente.

Quando uma oferta aparece, o Copiloto fala "Vale a pena..." ou "Não vale...". Se você aceitar
no app de entrega, diga **"aceitei"** (ou toque em ACEITEI NO APP). A partir daí ele organiza
as paradas e fala a próxima. Ao chegar, diga **"coletado"** ou **"entregue"**.

**Comandos de voz** (toque em FALAR COMANDO, ou espere o app perguntar):

| Diga | O que acontece |
| --- | --- |
| "aceitei" | Registra a última oferta e reorganiza a rota |
| "coletado" / "entregue" | Confirma a parada (só vale se for do tipo certo) |
| "próxima" | Repete a próxima parada |
| "pausa" / "vou almoçar" | Para de avisar ofertas por 40 min |
| "voltei" | Volta a avisar |
| "quanto fiz hoje" | Ganho, entregas, R$/km e R$/hora do dia |

Ao ficar offline, o app mostra o **resumo do dia** e o histórico de cada oferta com o motivo da decisão.

## Próximo passo: capturar as telas (Fase 0 do roadmap)

O leitor genérico adivinha valor e distâncias, mas cada app mostra a oferta de um jeito.
Para criar o leitor certo de cada app:

1. Deixe ligado **"Gravar telas para treinar os leitores"** (já vem ligado).
2. Trabalhe normalmente um turno, deixando aparecerem pelo menos **20 ofertas** de cada app.
3. Em **Ver capturas**, toque numa tela de oferta: o app mostra o que o leitor entendeu
   (valor, km, endereços) e todos os textos da tela na ordem. Se estiver certo, ótimo;
   se não, é isso que o adaptador específico vai corrigir.
4. **Copiar tudo** e cole o conteúdo num arquivo `.txt`.
5. Mande esse arquivo para mim: com ele eu escrevo o adaptador específico do app
   (ex.: `AdaptadorLalamove`) e registro em `adaptadores/Adaptadores.kt`.

As capturas ficam **só no seu celular** e podem conter endereços de clientes: apague em
**Ver capturas > Apagar** depois de usar.

## Limitações conhecidas do MVP

- **Distâncias**: sem chave, usa linha reta × 1,35 a 22 km/h. Com uma chave grátis do
  [OpenRouteService](https://openrouteservice.org) (cole em Regras), usa distâncias e tempos por
  ruas reais, com UMA chamada por oferta ou reorganização. O ORS usa tempos típicos, **não o
  trânsito ao vivo**; para trânsito real, implemente `ProvedorDeDistancia` com a Google Routes API (paga).
  Se a internet cair ou o limite diário do plano grátis acabar, o app volta sozinho para a estimativa.
- **Endereços → coordenadas** com o Geocoder do Android: às vezes falha. Quando falha, o motor
  avalia só pelos km mostrados na tela ("modo simples") e a oferta não entra no organizador de rota.
- **Regiões** são círculos a partir de uma base. Desenhar áreas no mapa fica para a Fase 2.
- Só Android. O iPhone não permite um app ler a tela de outro.

## Estrutura

```
copiloto-entregador/
├── core/   Kotlin puro (sem Android): regras, motor, organizador, leitor de texto + testes
└── app/    Android: leitor de tela, voz, GPS, telas em Jetpack Compose
```
