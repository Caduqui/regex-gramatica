import org.service.LetraService
import org.service.ParserService

static void main(String[] args) {
    String fonte = args ? args[0] : '/Construção-Chico Buarque.txt'
    LetraService letraService = fonte ==~ /(?i)https?:\/\/.+/ ? LetraService.deUrl(fonte) : new File(fonte).exists() ? LetraService.deArquivo(fonte) : new LetraService(fonte)

    String letra = letraService.getLetraCompleta()
    ParserService parser = new ParserService()

    imprimir 'Palavras com ç, ã ou õ', parser.getPalavrasComCedilhaOuTil(letra)
    imprimir 'Frases que se repetem', parser.getFrasesRepetidas(letra).collect { k, v -> "$k: $v" }
    imprimir 'Palavras com ditongo', parser.getDitongos(letra)
    imprimir 'Palavras com tritongo', parser.getTritongos(letra)
    imprimir 'Palavras com hiato', parser.getHiatos(letra)
    imprimir 'Frases de exatamente 4 palavras', parser.getFrasesComQuatroPalavras(letra)
    imprimir 'Proparoxítonas', parser.getProparoxitonas(letra)
    println "\n Texto sem plurais \n${parser.removerPlurais(letra)}"
}

static void imprimir(String titulo, List itens) {
    println "\n ${titulo} (${itens.size()}) "
    itens.each { println "  - $it" }
}
