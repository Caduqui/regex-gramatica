package org.service

import java.text.Normalizer
import java.util.regex.Pattern

class ParserService {

    private static final Locale PT_BR = Locale.of('pt', 'BR')

    private static final String V = 'aeiouáéíóúâêôãõàü'

    /** nunca são semivogais na escrita, a não ser em ão/ãe/õe */
    private static final String FORTE = 'aeoáéóâêô'

    private static final Pattern PALAVRA = ~/\p{L}++(?:-\p{L}++)*+/

    private static final Pattern CEDILHA_OU_TIL = ~/[çãõ]/

    private static final String IU_EH_VOGAL = "(?:nh|[lmnrz](?![${V}]))"

    // tritongo: semivogal + vogal + semivogal
    // Sempre depois de q/g: Paraguai, iguais, saguão, saguões, enxaguou, quão, deságuam
    // "que/gue" ficam de fora: em queijo/cheguei o "u" não é pronunciado (é dígrafo)

    private static final Pattern TRITONGO = ~/[qg][uü](?:a[iu]|ão|õe|ou|am$)|[qg]ü[eé][iu]/

    private static final List<Pattern> DITONGOS = [
            ~"(?:[${FORTE}][iu]|(?<![qg])ui|iu)(?!${IU_EH_VOGAL})",
            ~/[ãõ][eoi]/,
            ~/(?:am|[eé]m|[eé]ns)$/,
            ~"[qg]u[aoáóâô]",
            ~"[áéíóúâêô][^${V}]*[iu][aeo]s?\$",
            // decrescente oral: vogal + semivogal i/u (pai, meu, céu, herói, muito, partiu)
            // decrescente nasal escrito com til (mão, mãe, põe, cãibra)
            // decrescente nasal em -am / -em finais, pronunciados [ɐ̃w] / [ẽj] (cantam, também, bem)
            // crescente: qu/gu + a/o com o u pronunciado (quando, qual, guarda, água)
            // crescente: semivogal + vogal no fim de paroxítona acentuada (história, série, água, tênue)
    ]

    private static final Pattern DITONGO_CRESCENTE_FINAL = ~"([áéíóúâêô][^${V}]*)[iu]([aeo]s?)\$"

    private static final List<Pattern> HIATOS = [
            ~/([aeiou])\1/,
            ~"(?:[${FORTE}]|(?<![qg])[iu])[íú]",
            ~"[${FORTE}][${FORTE}ãõ]",
            ~"(?<![qg${V}])[iu][${FORTE}ãõ]",
            ~"(?:[${FORTE}]|(?<![qg])[iu])[iu](?=${IU_EH_VOGAL}|[iu])",
            // vogais iguais (voo, leem, caatinga, xiita)
            // vogal + í/ú acentuado (saída, país, saúde, baú)
            // duas vogais fortes (poeta, teatro, coelho, leão) - "ão/õe/ãe" não entram porque o til fica na 1ª
            // i/u + vogal forte, sem ser semivogal de um ditongo anterior nem u de qu/gu (lua, dia, piada, ciência)
            // vogal + i/u que fica em outra sílaba (ra-i-nha, a-in-da, ju-iz, sa-ir, ru-im, sa-iu)
    ]

    /** "ao"/"aos" são pronunciados como ditongo [aw], apesar da grafia de duas vogais fortes. */
    private static final Pattern AO_CONTRACAO = ~/aos?/

    private static final Pattern PROPAROXITONA = ~"^.*[áéíóúâêô][iu]?(?:[^${V}]+[${V}]+){2}[^${V}]*\$"

    private static final Pattern PALAVRA_TERMINADA_EM_S = ~/(?<![\p{L}-])\p{L}+?e?s(?![\p{L}-])/

    private static final Set<String> NAO_PLURAIS = [
            'mas', 'mais', 'menos', 'pois', 'depois', 'após', 'atrás', 'detrás', 'através', 'antes', 'apenas',
            'jamais', 'demais', 'lápis', 'ônibus', 'vírus', 'pires', 'tênis', 'simples', 'três', 'seis', 'mês',
            'gás', 'país', 'deus', 'adeus', 'nós', 'vós', 'português', 'inglês', 'francês', 'freguês', 'quis', 'pus',
    ] as Set

    List<String> getPalavras(String texto) {
        normalizar(texto).findAll(PALAVRA)
    }

    List<String> getPalavrasComCedilhaOuTil(String texto) {
        palavrasDistintas(texto).findAll { it =~ CEDILHA_OU_TIL }
    }

    /**
     * Trechos de pelo menos {@code minPalavras} palavras que aparecem mais de uma vez dentro dos versos,
     * com a quantidade de ocorrências.
     *
     * Só fica o MAIOR trecho: um trecho que está dentro de outro maior com a mesma contagem é descartado
     * ("se fosse a chuva" some se "como se fosse a chuva" se repete o mesmo número de vezes). Se o trecho
     * menor se repete MAIS vezes que o maior, ele fica, porque aparece também em outros lugares.
     *
     * Ordem: mais repetições primeiro, depois os trechos maiores.
     */
    Map<String, Integer> getFrasesRepetidas(String texto, int minPalavras = 3) {
        Map<String, Integer> contagem = [:]
        Map<String, String> primeiraGrafia = [:]

        frases(texto).each { frase ->
            List<String> palavras = frase.findAll(PALAVRA)        // regex PALAVRA: ignora vírgulas, aspas etc.
            for (int tamanho = minPalavras; tamanho <= palavras.size(); tamanho++) {
                for (int inicio = 0; inicio + tamanho <= palavras.size(); inicio++) {
                    String trecho = palavras.subList(inicio, inicio + tamanho).join(' ')
                    String chave = trecho.toLowerCase(PT_BR)
                    contagem[chave] = (contagem[chave] ?: 0) + 1
                    primeiraGrafia.putIfAbsent(chave, trecho)
                }
            }
        }

        Map<String, Integer> repetidos = contagem.findAll { chave, vezes -> vezes > 1 }
        Map<String, Integer> maiores = repetidos.findAll { chave, vezes ->
            !repetidos.any { outra, outrasVezes -> outra != chave && outrasVezes == vezes && contemTrecho(outra, chave) }
        }

        maiores.entrySet()
                .sort { a, b -> b.value <=> a.value ?: b.key.split(' ').size() <=> a.key.split(' ').size() }
                .collectEntries { [(primeiraGrafia[it.key]): it.value] } as LinkedHashMap
    }

    /** "como se fosse a chuva" contém "se fosse a"? Compara palavras inteiras (com espaços nas pontas). */
    private static boolean contemTrecho(String maior, String menor) {
        " ${maior} ".contains(" ${menor} ")
    }

    List<String> getFrasesComQuatroPalavras(String texto) {
        Pattern quatroPalavras = ~"^[^\\p{L}]*(?:${PALAVRA}[^\\p{L}]+){3}${PALAVRA}[^\\p{L}]*\$"
        frases(texto).findAll { it ==~ quatroPalavras }.unique()
    }

    boolean contemTritongo(String palavra) {
        minuscula(palavra) =~ TRITONGO
    }

    boolean contemDitongo(String palavra) {
        String semTritongo = minuscula(palavra).replaceAll(TRITONGO, '_')
        DITONGOS.any { semTritongo =~ it }
    }

    boolean contemHiato(String palavra) {
        String p = minuscula(palavra)
        if (p ==~ AO_CONTRACAO) {
            return false
        }
        String semCrescenteFinal = p.replaceFirst(DITONGO_CRESCENTE_FINAL, '$1_$2')
        HIATOS.any { semCrescenteFinal =~ it }
    }

    boolean ehProparoxitona(String palavra) {
        minuscula(palavra) ==~ PROPAROXITONA
    }

    List<String> getDitongos(String texto) { palavrasDistintas(texto).findAll { contemDitongo(it) } }

    List<String> getTritongos(String texto) { palavrasDistintas(texto).findAll { contemTritongo(it) } }

    List<String> getHiatos(String texto) { palavrasDistintas(texto).findAll { contemHiato(it) } }

    List<String> getProparoxitonas(String texto) { palavrasDistintas(texto).findAll { ehProparoxitona(it) } }

    String removerPlurais(String texto) {
        normalizar(texto).replaceAll(PALAVRA_TERMINADA_EM_S) { String palavra ->
                    minuscula(palavra) in NAO_PLURAIS ? palavra : ''
                }
                .replaceAll(/[ \t]+([,.;:!?])/, '$1')
                .replaceAll(/[ \t]{2,}/, ' ')
                .replaceAll(/(?m)^[ \t]+|[ \t]+$/, '')
    }

    private List<String> frases(String texto) {
        normalizar(texto)
                .split(/\R/)
                .collect { it.replaceAll(/\s+/, ' ').replaceAll(/[\s.,;:!?…]+$/, '').trim() }
                .findAll { it }
    }

    private List<String> palavrasDistintas(String texto) {
        getPalavras(texto).collect { minuscula(it) }.unique()
    }

    private static String minuscula(String palavra) {
        normalizar(palavra).toLowerCase(PT_BR)
    }

    private static String normalizar(String texto) {
        Normalizer.normalize(texto, Normalizer.Form.NFC)
    }
}
