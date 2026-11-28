package org.service

import spock.lang.Specification

import java.nio.file.Files
import java.nio.file.Path

class LetraServiceSpec extends Specification {

    static final String CONTEUDO_ESPERADO =
            'Primeira linha do arquivo de teste\nSegunda linha com acentuação: canção, ação\n'

    def "deve retornar a letra completa de um recurso do classpath"() {
        given: "um service apontando para o arquivo de teste"
        LetraService service = new LetraService('/letra-exemplo.txt')

        when: "a letra é solicitada"
        String resultado = service.getLetraCompleta()

        then: "o conteúdo é lido inteiro e em UTF-8"
        resultado == CONTEUDO_ESPERADO
    }

    def "deve lançar erro claro quando o recurso não existe"() {
        when:
        new LetraService('/nao-existe.txt').getLetraCompleta()

        then:
        IllegalArgumentException e = thrown()
        e.message.contains('/nao-existe.txt')
    }

    def "deve ler a letra de um arquivo qualquer do disco"() {
        given:
        Path arquivo = Files.createTempFile('letra', '.txt')
        Files.writeString(arquivo, 'texto no disco, com ç e ã')

        expect:
        LetraService.deArquivo(arquivo.toString()).getLetraCompleta() == 'texto no disco, com ç e ã'

        cleanup:
        Files.deleteIfExists(arquivo)
    }

    def "deve extrair a letra de um HTML usando um regex para o trecho desejado"() {
        given: "uma página com menu, script e a letra dentro de uma div"
        String html = '''
            <html><head><script>var x = "<p>não sou letra</p>";</script></head>
            <body>
              <nav>Menu do site</nav>
              <div class="letra"><p>Primeiro verso &amp; mais<br/>Segundo verso</p><p>Terceiro&nbsp;verso</p></div>
              <footer>Rodapé</footer>
            </body></html>'''

        when:
        String texto = LetraService.deHtml(html, ~/(?s)<div class="letra">(.*?)<\/div>/).getLetraCompleta()

        then:
        texto == 'Primeiro verso & mais\nSegundo verso\nTerceiro verso'
    }

    def "sem regex de trecho, o HTML inteiro vira texto sem tags nem scripts"() {
        expect:
        LetraService.deHtml('<h1>Título</h1><script>alert(1)</script><p>corpo</p>').getLetraCompleta() == 'Título\ncorpo'
    }
}
