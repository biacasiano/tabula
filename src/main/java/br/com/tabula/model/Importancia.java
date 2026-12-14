package br.com.tabula.model;

/**
 * Nível de importância de um evento.
 * Quanto maior a importância, maior a opacidade (alpha) do cartão no quadro.
 */
public enum Importancia {
    BAIXA("Baixa", 0.35f),
    MEDIA("Média", 0.55f),
    ALTA("Alta", 0.78f),
    URGENTE("Urgente", 1.00f);

    private final String rotulo;
    private final float alpha;

    Importancia(String rotulo, float alpha) {
        this.rotulo = rotulo;
        this.alpha = alpha;
    }

    public String getRotulo() {
        return rotulo;
    }

    /**
     * Retorna a opacidade associada (entre 0.0f e 1.0f).
     */
    public float getAlpha() {
        return alpha;
    }

    @Override
    public String toString() {
        return rotulo;
    }
}
