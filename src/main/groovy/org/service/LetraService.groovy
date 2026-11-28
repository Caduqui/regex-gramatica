package org.service

import java.nio.file.Files
import java.nio.file.Path
import java.util.regex.Matcher
import java.util.regex.Pattern

class LetraService {

    private final Closure<String> fonte

    LetraService(String caminhoRecurso) {
        this({ lerRecurso(caminhoRecurso) })
    }

    private LetraService(Closure<String> fonte) {
        this.fonte = fonte
    }

    static LetraService deArquivo(String caminho) {
        new LetraService({ Files.readString(Path.of(caminho)) })
    }

    static LetraService deUrl(String url, Pattern trecho = null) {
        new LetraService({ extrairTextoDeHtml(URI.create(url).toURL().getText('UTF-8'), trecho) })
    }

    static LetraService deHtml(String html, Pattern trecho = null) {
        new LetraService({ extrairTextoDeHtml(html, trecho) })
    }

    String getLetraCompleta() {
        fonte.call()
    }

    private static String lerRecurso(String caminho) {
        InputStream stream = LetraService.getResourceAsStream(caminho)
        if (stream == null) {
            throw new IllegalArgumentException("Recurso não encontrado no classpath: ${caminho}")
        }
        stream.withCloseable { it.getText('UTF-8') }
    }

    private static String extrairTextoDeHtml(String html, Pattern trecho) {
        String conteudo = html
        if (trecho != null) {
            Matcher m = trecho.matcher(html)
            if (!m.find()) {
                throw new IllegalArgumentException("O trecho ${trecho} não foi encontrado no HTML")
            }
            conteudo = m.group(1)
        }

        conteudo
                .replaceAll(/(?is)<(script|style)\b.*?<\/\1>/, '')              // remove scripts/estilos inteiros
                .replaceAll(/(?i)<br\s*\/?>|<\/(p|div|h[1-6]|li)>/, '\n')        // quebras de linha "visuais"
                .replaceAll(/<[^>]+>/, '')                                      // remove as demais tags
                .replaceAll(/&nbsp;/, ' ')
                .replaceAll(/&quot;/, '"')
                .replaceAll(/&#39;|&apos;/, "'")
                .replaceAll(/&lt;/, '<')
                .replaceAll(/&gt;/, '>')
                .replaceAll(/&#(\d+);/) { all, codigo -> new String(Character.toChars(codigo as int)) }
                .replaceAll(/&amp;/, '&')                                       // por último, para não gerar entidades novas
                .replaceAll(/(?m)^[ \t]+|[ \t]+$/, '')                          // trim de cada linha
                .replaceAll(/\n{2,}/, '\n')                                     // remove linhas vazias
                .trim()
    }
}
