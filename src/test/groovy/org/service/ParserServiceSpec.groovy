package org.service

import spock.lang.Specification
import spock.lang.Subject
import spock.lang.Unroll

class ParserServiceSpec extends Specification {

    @Subject
    ParserService parser = new ParserService()

    // Texto original de exemplo (não é a letra da música): serve para testar o parser em qualquer texto
    static final String TEXTO = '''\
A lua cheia iluminou a estação vazia.
O poeta caminhou pela praia sozinho
Meu pai comprou pão e queijo
A lua cheia iluminou a estação vazia.
Bebi água bem gelada
O saguão do hotel no Paraguai era enorme
Ele saiu muito cedo.
Meu pai comprou pão e queijo
Pra lá e pra cá
A lua cheia iluminou a estação vazia'''

    def "deve separar as palavras do texto ignorando pontuação"() {
        expect:
        parser.getPalavras('Olá, mundo! Dá-me um café... "agora"?') == ['Olá', 'mundo', 'Dá-me', 'um', 'café', 'agora']
    }

    def "deve listar palavras que contenham ç, ã ou õ, sem repetir, na ordem em que aparecem"() {
        given:
        String texto = 'A Canção da estação fala de corações, de uma criança na praça e da canção de novo'
        List<String> esperado = ['canção', 'estação', 'corações', 'criança', 'praça']

        when:
        List<String> retornado = parser.getPalavrasComCedilhaOuTil(texto)

        then:
        retornado == esperado
    }

    def "deve retornar as frases que se repetem e quantas vezes se repetem"() {
        given:
        Map<String, Integer> esperado = [
                'A lua cheia iluminou a estação vazia': 3,
                'Meu pai comprou pão e queijo'        : 2,
        ]

        when:
        Map<String, Integer> retornado = parser.getFrasesRepetidas(TEXTO)

        then: "pontuação final e espaços extras não impedem a comparação"
        retornado == esperado
    }

    static final String VERSOS_PARECIDOS = '''\
Ele correu pela rua como se fosse o vento
Ela dançou na sala como se fosse a chuva
Ele correu pela rua como se fosse a chuva'''

    def "deve encontrar trechos repetidos dentro de versos diferentes, ficando só com o maior trecho"() {
        given: "'se fosse a chuva' some porque está dentro de 'como se fosse a chuva' com a mesma contagem"
        Map<String, Integer> esperado = [
                'como se fosse'                    : 3,
                'Ele correu pela rua como se fosse': 2,
                'como se fosse a chuva'            : 2,
        ]

        when:
        Map<String, Integer> retornado = parser.getFrasesRepetidas(VERSOS_PARECIDOS)

        then: "'como se fosse' fica porque se repete mais vezes do que os trechos maiores que o contêm"
        retornado == esperado

        and: "ordenado por mais repetições e depois por tamanho"
        retornado.keySet() as List == ['como se fosse', 'Ele correu pela rua como se fosse', 'como se fosse a chuva']
    }

    def "deve permitir escolher o tamanho mínimo do trecho repetido"() {
        expect:
        parser.getFrasesRepetidas(VERSOS_PARECIDOS, 5) == [
                'Ele correu pela rua como se fosse': 2,
                'como se fosse a chuva'            : 2,
        ]
    }

    def "maiúsculas e pontuação no meio da frase não impedem a comparação"() {
        expect:
        parser.getFrasesRepetidas('Por favor, venha cedo\npor favor venha cedo!') == ['Por favor venha cedo': 2]
    }

    def "um trecho repetido não atravessa a quebra de linha"() {
        expect:
        parser.getFrasesRepetidas('um dois\ntrês quatro\num dois\ntrês quatro').isEmpty()
    }

    def "deve identificar frases de exatamente 4 palavras"() {
        expect:
        parser.getFrasesComQuatroPalavras(TEXTO) == ['Bebi água bem gelada', 'Ele saiu muito cedo']
    }

    def "palavras com hífen contam como uma palavra só na frase de 4 palavras"() {
        expect:
        parser.getFrasesComQuatroPalavras('Dá-me um café agora\nUm dois três\nUm dois três quatro cinco') == ['Dá-me um café agora']
    }

    @Unroll
    def "'#palavra' contém ditongo? #esperado"() {
        expect:
        parser.contemDitongo(palavra) == esperado

        where:
        palavra    || esperado
        // decrescentes orais
        'pai'      || true
        'meu'      || true
        'céu'      || true
        'herói'    || true
        'sou'      || true
        'beijo'    || true
        'noite'    || true
        'muito'    || true
        'fui'      || true
        'partiu'   || true
        'cuidado'  || true
        'baile'    || true
        'azuis'    || true
        'praia'    || true
        // nasais
        'mão'      || true
        'mãe'      || true
        'põe'      || true
        'cãibra'   || true
        'cantam'   || true
        'também'   || true
        // crescentes
        'quando'   || true
        'água'     || true
        'história' || true
        'série'    || true
        'tênue'    || true
        // sem ditongo
        'saída'    || false
        'país'     || false
        'rainha'   || false
        'ainda'    || false
        'juiz'     || false
        'sair'     || false
        'ruim'     || false
        'lua'      || false
        'dia'      || false
        'poeta'    || false
        'carro'    || false
        'quilo'    || false
        'guerra'   || false
        'Paraguai' || false
    }

    def "deve listar todas as palavras do texto que contêm ditongo"() {
        expect:
        parser.getDitongos('Meu pai foi à praia e a lua apareceu') == ['meu', 'pai', 'foi', 'praia', 'apareceu']
    }

    @Unroll
    def "'#palavra' contém tritongo? #esperado"() {
        expect:
        parser.contemTritongo(palavra) == esperado

        where:
        palavra     || esperado
        'Paraguai'  || true
        'iguais'    || true
        'saguão'    || true
        'saguões'   || true
        'enxaguou'  || true
        'quaisquer' || true
        'quão'      || true
        'deságuam'  || true
        'quando'    || false
        'queijo'    || false
        'cheguei'   || false
        'água'      || false
        'pai'       || false
        'aguentar'  || false
    }

    def "deve listar todas as palavras do texto que contêm tritongo"() {
        expect:
        parser.getTritongos(TEXTO) == ['saguão', 'paraguai']
    }

    @Unroll
    def "'#palavra' contém hiato? #esperado"() {
        expect:
        parser.contemHiato(palavra) == esperado

        where:
        palavra    || esperado
        'saída'    || true
        'país'     || true
        'saúde'    || true
        'baú'      || true
        'lua'      || true
        'dia'      || true
        'poeta'    || true
        'voo'      || true
        'leem'     || true
        'caatinga' || true
        'teatro'   || true
        'leão'     || true
        'piada'    || true
        'criança'  || true
        'rainha'   || true
        'ainda'    || true
        'juiz'     || true
        'sair'     || true
        'ruim'     || true
        'coelho'   || true
        'ciência'  || true
        'saiu'     || true
        'caiu'     || true
        'pai'      || false
        'céu'      || false
        'mão'      || false
        'quando'   || false
        'água'     || false
        'história' || false
        'guerra'   || false
        'queijo'   || false
        'muito'    || false
        'praia'    || false
        'seguir'   || false
        'quinze'   || false
    }

    def "deve listar todas as palavras do texto que contêm hiato"() {
        expect:
        parser.getHiatos(TEXTO) == ['lua', 'vazia', 'poeta', 'saiu']
    }

    @Unroll
    def "'#palavra' é proparoxítona? #esperado"() {
        expect:
        parser.ehProparoxitona(palavra) == esperado

        where:
        palavra      || esperado
        'última'     || true
        'lâmpada'    || true
        'pássaro'    || true
        'máquina'    || true
        'náufrago'   || true
        'ônibus'     || true
        'árvore'     || true
        'público'    || true
        'príncipe'   || true
        'Lógica'     || true
        'história'   || false
        'série'      || false
        'café'       || false
        'fácil'      || false
        'você'       || false
        'órfão'      || false
        'casa'       || false
        'construção' || false
    }

    def "deve extrair as proparoxítonas do texto"() {
        expect:
        parser.getProparoxitonas('O pássaro pousou na lâmpada da fábrica pela última vez, que história!') ==
                ['pássaro', 'lâmpada', 'fábrica', 'última']
    }

    def "deve limpar o texto retirando as palavras no plural terminadas em s/es"() {
        given:
        String texto = 'As casas velhas tinham paredes azuis\nmas o lápis caiu depois de três dias'

        expect: "palavras invariáveis ou singulares terminadas em s (mas, lápis, depois, três) ficam"
        parser.removerPlurais(texto) == 'tinham\nmas o lápis caiu depois de três'
    }
}
