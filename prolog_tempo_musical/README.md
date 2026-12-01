# Regras de tempo musical (paradigma lógico, Prolog)

Implementação em Prolog das regras de tempo musical do trabalho integrado (Paradigmas da Programação + Sistemas Multimídia). Este programa **não processa áudio**: ele calcula os parâmetros de tempo que os outros paradigmas usam, a partir do BPM.

Em especial, o delay de 250 ms usado nos efeitos vem daqui: `delay_ms(120, colcheia, Ms)` retorna `250.0`.

## O que o código define

**Fatos** (`figura/2`): quanto cada figura vale em batidas, com a semínima valendo 1.

| Figura | Batidas |
|---|---|
| `semibreve` | 4 |
| `minima` | 2 |
| `seminima` | 1 |
| `colcheia_pont` | 0,75 |
| `colcheia` | 0,5 |
| `semicolcheia` | 0,25 |

**Regras:**

| Predicado | Significado |
|---|---|
| `duracao_batida(+BPM, -Seg)` | duração de uma batida: `60 / BPM` |
| `duracao_compasso(+BPM, +Batidas, -Seg)` | duração de um compasso |
| `loop_cabe(+BPM, +Batidas, +DuracaoLoop)` | verdadeiro se o loop dura um número inteiro de compassos (tolerância de 10 ms) |
| `delay_segundos(+BPM, +Figura, -Seg)` | delay sincronizado ao BPM, em segundos |
| `delay_ms(+BPM, +Figura, -Ms)` | o mesmo, em milissegundos |
| `delay_amostras(+BPM, +Figura, +Taxa, -N)` | o mesmo, em amostras de áudio |

`demo` mostra tudo isso para 120 BPM em compasso 4/4, e `medir_tempo` mede o tempo de CPU de 100.000 consultas a `delay_ms/3`.

## Como rodar

Requisito: [SWI-Prolog](https://www.swi-prolog.org/).

Rodar a demonstração:

```bash
cd prolog_tempo_musical
swipl -q -g demo -t halt tempo_musical.pl
```

Ou, no modo interativo:

```bash
swipl tempo_musical.pl
```

```prolog
?- delay_ms(120, colcheia, Ms).
Ms = 250.0.

?- delay_amostras(120, seminima, 44100, N).
N = 22050.

?- loop_cabe(120, 4, 3.0).
false.
```

## Saída da demonstração

```
BPM: 120
Batida: 0.5 s | Compasso (4/4): 2.0 s
Loop de 2.0 s cabe no compasso: sim
Loop de 4.0 s cabe no compasso: sim
Loop de 3.0 s cabe no compasso: nao
Delay de seminima: 0.5 s = 500.0 ms = 22050 amostras a 44100 Hz
Delay de colcheia: 0.25 s = 250.0 ms = 11025 amostras a 44100 Hz
Delay de colcheia_pont: 0.375 s = 375.0 ms = 16538 amostras a 44100 Hz
Delay de semicolcheia: 0.125 s = 125.0 ms = 5513 amostras a 44100 Hz
Tempo de execucao: 25.566 ms para 100000 consultas
```

Como ler:

- Um loop de 2 s ou 4 s cabe (1 ou 2 compassos); um de 3 s não, porque equivale a 1,5 compasso.
- Os arredondamentos em amostras vêm de `round(segundos * 44100)`: 0,375 s dá 16537,5, que vira 16538, e 0,125 s dá 5512,5, que vira 5513.
- O tempo de execução varia conforme a máquina: [informar o processador usado]. Como o Prolog só calcula parâmetros e não processa amostras, esse tempo não é comparável ao dos efeitos de áudio nos outros paradigmas.

## Declaração de uso de IA

Este README foi escrito com auxílio do Claude (Anthropic) e revisado por Davy Lucas.
