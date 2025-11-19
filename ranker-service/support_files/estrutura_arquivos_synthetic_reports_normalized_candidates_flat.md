# Estrutura dos arquivos e significado dos campos

Abaixo descrevo a estrutura geral dos dois arquivos usados no pipeline: `synthetic_reports_normalized.jsonl` e `candidates_flat.csv`. Para cada campo eu indico o **tipo esperado**, a **origem** (de onde vem) e a **utilidade** (por que existe / como será usado no pipeline e na UI).

---

## 1) `synthetic_reports_normalized.jsonl` — estrutura interna (cada linha = um JSON)

Exemplo (simplificado):

```json
{
  "report_id": "efbebaeb-bd73-41c1-bf54-51f8f7fcfdab",
  "user_id": 1,
  "period_start": "2025-03-11",
  "period_end": "2025-04-09",
  "transactions": [ ... ],
  "transactions_sample": [ ... ],
  "revenues": [ ... ],
  "categories": [ ... ],
  "total_expenses": 9095.34,
  "total_revenues": 2472.6,
  "saving_rate": 0.0,
  "metas": [ ... ],
  "candidates": [ ... ]
}
```

### Significado dos campos (campo → tipo → origem → utilidade)

- **`report_id`** — *string (UUID)Origem:* gerador de relatórios / backend.*Utilidade:* identificador único do relatório (vincula candidates, logs e eventos de feedback).
- **`user_id`** — *intOrigem:* usuário dono dos dados.*Utilidade:* joins, splits por usuário (evitar leakage) e personalização.
- **`period_start`, `period_end`** — *string ISO dateOrigem:* parâmetros do filtro de relatório.*Utilidade:* janela temporal do relatório — usada para calcular `months_left`, tendências, etc.
- **`transactions`** — *lista de objetos*Cada transação tem: `id`, `date`, `amount`, `category`, `description_norm`, `recurring`.*Origem:* dados do usuário / generator.*Utilidade:* contexto de baixo nível; usados por candidates que referenciam transações (`tx_id`) e para extrair features (outliers, médias, recorrência).
- **`transactions_sample`** — *listaOrigem:* subset do `transactions` (por performance) — tipicamente top-N por valor + amostra aleatória.*Utilidade:* enviado ao frontend / modelo quando a lista completa é grande.
- **`revenues`** — *lista* (semelhante a `transactions` mas para receitas)*Utilidade:* cálculo de `saving_rate`, sazonalidade, fontes de renda.
- **`categories`** — *lista de {name, total}*

  - `name` — *string normalizada*
  - `total` — *float*
    *Origem:* agregação a partir de `transactions`.
    *Utilidade:* base para detectar categorias grandes (ex.: pct > 30%), gerar candidates do tipo `cut_category`.
- **`total_expenses`, `total_revenues`** — *floatOrigem:* agregados calculados.*Utilidade:* KPIs, cálculo de `saving_rate`, normalização de features.
- **`saving_rate`** — *float* (0..1)*Origem:* fórmula `(revenues - expenses) / revenues` (ou 0).*Utilidade:* sinal de saúde financeira (trigger para `increase_savings`).
- **`metas`** — *lista* de metas com `id`, `name_norm`, `target`, `accumulated`, `deadline`*Utilidade:* gerar candidates `boost_meta`, calcular `percent_achieved`, `months_left`.
- **`candidates`** — *lista de objetos* (cada objeto = suggestion gerada por regras)
  Ex.: `type` (`cut_category`, `review_recurring`, `check_transaction`, `boost_meta`, `increase_savings`), `candidate_id`, `tx_id` se aplicável, `category_norm`, `pct`, `amount`, `score_base`, `template`.
  *Origem:* generator de regras que interpreta os agregados/transactions/metas do report.
  *Utilidade:* input para o ranker (ML) e para a UI — representa as sugestões candidatas que serão ordenadas/filtradas.


# OBS.: Então o fluxo é:

1 - Receber os dados do relatório (que serão: "report_id","user_id","period_start","period_end","transactions","transactions_sample","revenues","categories","total_expenses","total_revenues","saving_rate","metas","candidates") --> Gerar Candidates (através das regras) --> Anexar candidates para o JSON dos dados que será passado ao modelo que treinamos --> Geração de resposta pelo modelo

### Dúvida: Quem irá criar os candidates são as regras, correto? Mas em qual etapa essas regras geradoras de candidates irão entrar? Quais dados ela precisará para gerar os candidates?

### Observações importantes sobre o JSONL

- **Normalização:** neste arquivo as strings já estão normalizadas (`category`, `description_norm`, `name_norm`) para facilitar treino.
- **Validação recomendada:** `sum(categories[*].total)` ≈ `total_expenses` (tolerância pequena). Se houver grande diferença, investigar.
- **Tipos de dados:** converta `period_end`, `deadline`, `date` para `datetime` ao carregar; converta `amount` para `Decimal` se for produção financeira.
- **Campos opcionais:** `metas` e `candidates` podem estar vazios — o código deve lidar com arrays vazios.

---

## 2) `candidates_flat.csv` — estrutura interna (arquivo tabular / CSV)

Exemplo de linha (CSV):

```
report_id,user_id,candidate_id,type,score_base,pct,amount,meta_percent,months_left,label_accepted
efbebaeb-bd73-41c1-bf54-51f8f7fcfdab,1,da40e084-...,cut_category,0.9,0.393,,,,1
```

### Colunas e significados (coluna → tipo → origem → utilidade)

- **`report_id`** — *string (UUID)**Origem:* campo `report_id` do JSONL (liga candidate ao report).*Utilidade:* join com `synthetic_reports_normalized.jsonl` para enriquecer features.
- **`user_id`** — *int**Origem:* report.user_id*Utilidade:* splits por usuário, features históricas.
- **`candidate_id`** — *string (UUID)**Origem:* `candidates[*].candidate_id` no JSONL.*Utilidade:* audit trailing / rastrear feedback por candidate.
- **`type`** — *string categórica* (`cut_category`, `review_recurring`, `check_transaction`, `boost_meta`, `increase_savings`, ...)*Origem:* `candidates[*].type`*Utilidade:* feature categórica para o ranker; determina quais outras colunas são relevantes.
- **`score_base`** — *float* (heuristic score)*Origem:* `candidates[*].score_base`*Utilidade:* baseline heurística — serve como feature e baseline de comparação para o ML.
- **`pct`** — *float or NaN**Origem:* `candidates[*].pct` (ex.: categoria representa 0.393 dos gastos)*Utilidade:* relevante para `cut_category`. `NaN` quando não aplicável.
- **`amount`** — *float or NaN**Origem:* `candidates[*].amount` (valor de tx referenciado)*Utilidade:* para `review_recurring` / `check_transaction`. `NaN` em outros tipos.
- **`meta_percent`** — *float or NaN**Origem:* candidatos `boost_meta` (percentual acumulado)*Utilidade:* indica quão distante a meta está.
- **`months_left`** — *int or NaN**Origem:* cálculo entre `meta.deadline` e `report.period_end`*Utilidade:* urgência para `boost_meta`.
- **`label_accepted`** — *int (0/1)*  **(target para treino)**
  *Origem:* no seu dataset sintético, dado por `simulate_acceptance(c)`; em produção vem de eventos do usuário (click/ação/aceitação).
  *Utilidade:* variável alvo para treinar o ranker/classificador.

### Observações e melhores práticas sobre o CSV

- **Formato tabular ideal:** pronto para LightGBM/XGBoost; facilita amostragem, cross validation e feature engineering.
- **NaNs esperados:** cada tipo de candidate expõe apenas um subconjunto de colunas — trate NaNs com sentinelas (`-1` ou `0`) e flags de ausência (`*_is_na`) antes de treinar.
- **Ligação direta com JSONL:** `report_id` + `candidate_id` permitem reconstruir o contexto — faça `merge` com os agregados do JSONL para enriquecer as features (p.ex.: `total_expenses`, `saving_rate`, `n_transactions`, top category shares).
- **Rastreabilidade:** mantenha `candidate_id` no banco de produção para mapear feedback real e atualizar `label_accepted`.

---

## 3) Relação entre os dois arquivos e fluxo de uso

- **Geração**: o `generator` cria um `report` (JSONL) com `transactions`, `categories`, `metas` e também gera `candidates` (lista) aplicando regras sobre esse report.
- **Export**: cada candidate também é transformado/achado e salvo no `candidates_flat.csv` com algumas features selecionadas e — se disponível — o label (`label_accepted` ou NaN até receber feedback).
- **Treino**: para treinar o ranker, você:
  1. carrega `candidates_flat.csv` (cada linha = candidate),
  2. faz `merge` com agregados do JSONL (usando `report_id`) para adicionar `total_expenses`, `saving_rate`, `n_transactions`, `top_category_share`, etc.,
  3. aplica pré-processamento (fills, log(amount), encodings),
  4. treina (LightGBM/XGBoost) com target `label_accepted`.
- **Inferência no sistema ao vivo**:
  - Backend gera `candidates` (regras) a partir do report ativo → chama ranker com features (podem ser criadas on-the-fly a partir do report) → ranker retorna `score` → frontend mostra top-K sugestões.
- **Feedback**: ações do usuário (aceitou, ignorou, criou meta, cancelou assinatura) devem ser logadas e transformadas em `label_accepted` reais e adicionadas ao `candidates_flat` para retraining.

---

## 4) Validações e cuidados práticos (checklist)

- Validar **consistência**: cada `candidate` com `tx_id` deve referenciar um `transactions[].id` do mesmo `report_id`. Se não, marcar `tx_missing` ou embutir `tx_snapshot` no candidate.
- Verificar **soma das categories ≈ total_expenses** (tolerância 0.01).
- Converter datas (`period_end`, `deadline`, `transactions[].date`) para `datetime` no pipeline.
- Em produção, armazenar valores monetários com `Decimal` e só converter para `float` para ML (evitar perda de precisão em cálculos financeiros).
- Manter `transactions_sample` para performance no frontend — não enviar lista completa quando for grande.
- Adicionar campos opcionais úteis no CSV: `total_expenses`, `saving_rate`, `n_transactions` para evitar sempre ter que fazer merge durante experimentos.

---

## 5) Resumo em uma frase (prático)

- `synthetic_reports_normalized.jsonl` = **contexto rico por relatório** (transações normalizadas, agregados, metas, candidatos gerados).
- `candidates_flat.csv` = **dataset tabular** (uma linha por candidate) pronto para treinar o ranker — contém features-chave do candidate e o label (`label_accepted`) que é o alvo do modelo.

---

Se quiser, eu posso também gerar:

- um **JSON Schema** para validar `synthetic_reports_normalized.jsonl`; ou
- um **dicionário de dtypes** pandas para `candidates_flat.csv`;

Diga qual prefere e eu adiciono ao arquivo ou crio um novo.
