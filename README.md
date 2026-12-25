# FerroFix

App Android nativo (Kotlin) de correção de liga de aço:

- **Aumentar teor**: calcula quanto de aditivo adicionar, considerando a pureza
  e o aumento do peso total da carga (fórmula exata).
- **Diluir com aço**: calcula quanto de aço adicionar para baixar o teor.

Elementos: C, Si, Mn, P, S, Cr, Ni e Mo. Aceita vírgula ou ponto decimal.

## Gerar o APK

No GitHub: aba **Actions** → execução "Gerar APK do FerroFix" → **Artifacts** →
`ferrofix-apk`. Localmente: `gradle assembleDebug`.
