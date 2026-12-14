package br.com.tabula.model;

import java.time.DayOfWeek;

/**
 * Dias da semana exibidos como colunas no quadro semanal.
 */
public enum DiaSemana {
    SEGUNDA("Segunda-feira", "Seg", DayOfWeek.MONDAY),
    TERCA("Terça-feira", "Ter", DayOfWeek.TUESDAY),
    QUARTA("Quarta-feira", "Qua", DayOfWeek.WEDNESDAY),
    QUINTA("Quinta-feira", "Qui", DayOfWeek.THURSDAY),
    SEXTA("Sexta-feira", "Sex", DayOfWeek.FRIDAY),
    SABADO("Sábado", "Sáb", DayOfWeek.SATURDAY),
    DOMINGO("Domingo", "Dom", DayOfWeek.SUNDAY);

    private final String nome;
    private final String abreviacao;
    private final DayOfWeek dayOfWeek;

    DiaSemana(String nome, String abreviacao, DayOfWeek dayOfWeek) {
        this.nome = nome;
        this.abreviacao = abreviacao;
        this.dayOfWeek = dayOfWeek;
    }

    public String getNome() {
        return nome;
    }

    public String getAbreviacao() {
        return abreviacao;
    }

    public DayOfWeek getDayOfWeek() {
        return dayOfWeek;
    }

    public static DiaSemana fromDayOfWeek(DayOfWeek dayOfWeek) {
        for (DiaSemana dia : values()) {
            if (dia.dayOfWeek == dayOfWeek) {
                return dia;
            }
        }
        throw new IllegalArgumentException("Dia da semana inválido: " + dayOfWeek);
    }

    @Override
    public String toString() {
        return nome;
    }
}
