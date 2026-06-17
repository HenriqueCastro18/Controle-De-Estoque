# 📦 Controle de Estoque

> Aplicação de terminal (CLI) para controlar o estoque de um **mercado/supermercado**, com
> **persistência em arquivo JSON**. Projeto de portfólio focado em arquitetura em camadas,
> persistência real e testes automatizados.

<p align="left">
  <img src="https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white" alt="Java 21">
  <img src="https://img.shields.io/badge/Maven-build-blue?logo=apachemaven&logoColor=white" alt="Maven">
  <img src="https://img.shields.io/badge/Jackson-JSON-brightgreen" alt="Jackson">
  <img src="https://img.shields.io/badge/JUnit-5-25A162?logo=junit5&logoColor=white" alt="JUnit 5">
  <img src="https://img.shields.io/badge/Mockito-tests-78A641" alt="Mockito">
  <img src="https://img.shields.io/badge/license-MIT-lightgrey" alt="MIT">
</p>

---

## 🎯 Sobre

Um segundo projeto em Java, subindo um degrau a partir de um CLI puro em memória: aqui os
dados **são salvos em disco** (JSON, via biblioteca Jackson) e há uma camada de **Repository**
isolando a regra de negócio do armazenamento.

Cada produto tem `sku` (código único), `name`, `brand`, `size` (volume/peso da embalagem, ex:
`2L`, `500g`, `1kg`), `price` e `quantity`.

## ✨ Funcionalidades

- ➕ Adicionar produto (recusa código duplicado)
- 📋 Listar produtos — com **valor total do estoque** e **alerta de estoque baixo**
- 🛒 Vender N unidades (recusa se faltar estoque)
- 🔄 Repor N unidades
- 🗑️ Remover produto
- 💾 Salva e carrega de JSON automaticamente (e começa vazio na primeira execução, sem quebrar)

## 📸 Telas

### Menu
![Menu](docs/screenshots/menu.png)

### Listagem (com valor total e alerta de estoque baixo)
![Listagem](docs/screenshots/listagem.png)

### Operações (venda e validações de regra)
![Operações](docs/screenshots/operacoes.png)

## 🛠️ Tecnologias

`Java 21` · `Maven` · `Jackson (databind)` · `JUnit 5` · `Mockito` · `AssertJ`

## 🏗️ Arquitetura

```
cli  ->  service  ->  repository (interface)  ->  JsonProductRepository (Jackson + arquivo)
                          ^
                model (Product)        exception (erros de domínio)
```

A regra de ouro: **o `service` não conhece arquivo nem JSON.** Ele depende só da interface
`ProductRepository`. A implementação com Jackson fica atrás dessa interface. Por isso dá pra
testar o service com um repository falso (Mockito) e trocar JSON por banco de dados sem mexer
na regra de negócio.

> A **interface (tela)** é em português, com rótulos do dia a dia ("Código", "Volume/Peso").
> Já os **nomes no código e as chaves do JSON são em inglês** (`sku`, `size`...), que é o
> padrão de mercado. Separar idioma da interface do idioma do código é o que apps reais fazem.

```
src/main/java/com/henrique/inventory/
├── Main.java                      # composition root (injeção de dependência na mão)
├── model/Product.java             # record imutável, price em BigDecimal
├── repository/
│   ├── ProductRepository.java     # INTERFACE (o que o service enxerga)
│   └── JsonProductRepository.java # implementação: Jackson + arquivo
├── service/InventoryService.java  # regras de negócio
├── exception/                     # exceções de domínio
└── cli/InventoryCli.java          # menu interativo
```

## 🚀 Como rodar

Pré-requisitos: **JDK 21** (o Maven vem junto via `./mvnw`, que baixa tudo sozinho).

```bash
# rodar os testes
./mvnw test

# gerar o jar executável e rodar
./mvnw package
java -jar target/controle-estoque-1.0.0.jar
```

No Windows, se o `java` padrão não for o 21, aponte o JDK 21 na mesma janela do terminal:

```powershell
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-21.0.11.10-hotspot"
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path
java -jar target\controle-estoque-1.0.0.jar
```

O app lê e grava em `data/products.json`. Se você apagar o arquivo, ele inicia com estoque
vazio sem quebrar.

> **Nota:** o `data/products.json` traz 30 produtos de mercado como exemplo. **Os preços são
> ilustrativos**, só para demonstração — não refletem preços reais de nenhuma loja.

## 🗂️ Formato do JSON

```json
[ {
  "sku" : "BEB-COCA-2L",
  "name" : "Coca-Cola",
  "brand" : "Coca-Cola",
  "size" : "2L",
  "price" : 9.99,
  "quantity" : 40
} ]
```

## 🧠 Decisões técnicas

<details>
<summary><b>Por que uma camada Repository (com interface)?</b></summary>

Para inverter a dependência. O `InventoryService` depende da abstração `ProductRepository`,
não da classe que mexe no arquivo. Na prática: nos testes injeto um mock do repository (service
testado isolado, sem tocar disco); em produção injeto a implementação Jackson. Se a persistência
virar Postgres, escrevo uma nova implementação da interface e o service **não muda uma linha**.
</details>

<details>
<summary><b>Por que <code>BigDecimal</code> no preço (e não <code>double</code>)?</b></summary>

`price` é dinheiro e precisa ser exato. Ponto flutuante binário não representa `0.1` direito
(`0.1 + 0.2 != 0.3`), e preço é somado e multiplicado (o valor total do estoque é uma soma de
`price * quantity`), então o erro se acumula. `BigDecimal` é base 10 e exato — mesma ideia do
`decimal` no C#.
</details>

<details>
<summary><b>Por que exceções de domínio customizadas?</b></summary>

Cada falha de negócio tem um tipo próprio (`DuplicateSkuException`, `ProductNotFoundException`,
`InsufficientStockException`) com mensagem clara. A CLI captura esses tipos específicos e mostra
uma mensagem amigável — nada de `catch (Exception)` genérico engolindo o erro. O único ponto que
embrulha uma exceção de baixo nível é o `StorageException`, que envolve o `IOException` do Jackson
**mantendo a causa original**.
</details>

<details>
<summary><b>Por que <code>record</code> imutável para o Product?</b></summary>

Sem setters: quando a quantidade muda (venda/reposição), o service cria um novo `Product` via
`withQuantity(...)`. Nunca existe um objeto pela metade. O Jackson desserializa o record direto
porque o projeto compila com a flag `-parameters` (ver `pom.xml`).
</details>

## ✅ Testes

```bash
./mvnw test
```

- **`InventoryServiceTest`** — regras de negócio com o repository **mockado** (Mockito): código
  duplicado, venda sem estoque, produto inexistente, validação de quantidade.
- **`JsonProductRepositoryTest`** — Jackson de verdade contra arquivo real (`@TempDir`):
  round-trip salva→carrega, arquivo inexistente, arquivo vazio e delete persistido.

---

Feito por **Henrique Castro** · [GitHub](https://github.com/HenriqueCastro18)
