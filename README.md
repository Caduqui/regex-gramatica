
## Notificação
A letra da música eu estava deixando em `src/main/resources/Construção-Chicho Buarque.txt`, como o repositório é público eu removi mas qualquer texto poder ser colocado no arquivo. 

## A ideia do projeto

O projeto separa duas responsabilidades:

`LetraService` responsável por onde vem o texto

`ParserService` responsável por extrair os elementos do texto


## Requisitos atendidos

Palavras com ç, ã ou õ com o método: `getPalavrasComCedilhaOuTil(texto)`

Frases que se repetem e quantas vezes com o método: `getFrasesRepetidas(texto, minPalavras = 3)`

Palavras com ditongo com os métodos: `getDitongos(texto)`, `contemDitongo(palavra)`

Palavras com tritongo com os métodos: `getTritongos(texto)`,`contemTritongo(palavra)` 

Palavras com hiato com os métodos: `getHiatos(texto)`, `contemHiato(palavra)` 

Frases de exatamente 4 palavras com o método: `getFrasesComQuatroPalavras(texto)` 

**Extra:** proparoxítonas com os métodos: `getProparoxitonas(texto)`, `ehProparoxitona(palavra)` 

**Extra:** texto sem palavras no plural com o método: `removerPlurais(texto)`

## Dificuldades e dúvidas

A maior dificuldade não foi o regex, e sim a gramática. Antes de escrever qualquer padrão precisei relembrar a diferença de vogal e semivogal, o que é um ditongo crescente, decrescente, oral e nasal, além do tritongo e do hiato.

Algumas palavras como: *mas*, *lápis*, *três*, *depois* e *Deus* terminam em "s" e não são plural. Pela forma da palavra não dá para diferenciar, então foi necessária uma lista de exceções (`NAO_PLURAIS`).

Para ler de sites, o HTML precisa virar texto. Senão `div`, `class`, `script` e `amp` entram nas listas como se fossem palavras. Isso exigiu uma sequência de `replaceAll` em que a ordem importa:
- Primeiro remover `<script>` e `<style>` inteiros.
- Depois transformar `<br>` e `</p>` em quebras de linha.
- Por fim decodificar as entidades, com `&amp;` por último.