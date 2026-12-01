:- encoding(utf8).

% Regras de tempo musical em Prolog
% Rodar: swipl -q -g demo -t halt tempo_musical.pl
% Ou, no modo interativo: swipl tempo_musical.pl   e depois consultar, ex.:  ?- delay_segundos(120, colcheia, S).

% ---------- Fatos ----------
% figura(Nome, DuracaoEmBatidas): quanto cada figura vale em batidas (semínima = 1 batida)
figura(semibreve,     4).
figura(minima,        2).
figura(seminima,      1).
figura(colcheia_pont, 0.75).
figura(colcheia,      0.5).
figura(semicolcheia,  0.25).

% ---------- Regras ----------
% duracao_batida(+BPM, -Segundos)
duracao_batida(BPM, Seg) :-
    Seg is 60 / BPM.

% duracao_compasso(+BPM, +BatidasPorCompasso, -Segundos)
duracao_compasso(BPM, Batidas, Seg) :-
    duracao_batida(BPM, DuracaoBatida),
    Seg is DuracaoBatida * Batidas.

% loop_cabe(+BPM, +BatidasPorCompasso, +DuracaoLoopSeg)
% Verdadeiro se o loop dura um número inteiro (>= 1) de compassos (tolerância de 10 ms).
loop_cabe(BPM, Batidas, DuracaoLoop) :-
    duracao_compasso(BPM, Batidas, Compasso),
    N is round(DuracaoLoop / Compasso),
    N >= 1,
    abs(DuracaoLoop - N * Compasso) < 0.01.

% delay_segundos(+BPM, +Figura, -Segundos): delay sincronizado ao BPM
delay_segundos(BPM, Figura, Seg) :-
    figura(Figura, Batidas),
    duracao_batida(BPM, DuracaoBatida),
    Seg is DuracaoBatida * Batidas.

% delay_ms(+BPM, +Figura, -Milissegundos)
delay_ms(BPM, Figura, Ms) :-
    delay_segundos(BPM, Figura, Seg),
    Ms is Seg * 1000.

% delay_amostras(+BPM, +Figura, +TaxaHz, -Amostras): o mesmo delay, em amostras de áudio
delay_amostras(BPM, Figura, Taxa, N) :-
    delay_segundos(BPM, Figura, Seg),
    N is round(Seg * Taxa).

% ---------- Demonstração ----------
demo :-
    BPM = 120,
    Batidas = 4,
    duracao_batida(BPM, B),
    duracao_compasso(BPM, Batidas, C),
    format("BPM: ~w~n", [BPM]),
    format("Batida: ~w s | Compasso (~w/4): ~w s~n", [B, Batidas, C]),
    forall(member(Loop, [2.0, 4.0, 3.0]),
           ( loop_cabe(BPM, Batidas, Loop)
             -> format("Loop de ~w s cabe no compasso: sim~n", [Loop])
             ;  format("Loop de ~w s cabe no compasso: nao~n", [Loop]) )),
    forall(member(F, [seminima, colcheia, colcheia_pont, semicolcheia]),
           ( delay_segundos(BPM, F, S),
             delay_ms(BPM, F, Ms),
             delay_amostras(BPM, F, 44100, N),
             format("Delay de ~w: ~w s = ~w ms = ~w amostras a 44100 Hz~n", [F, S, Ms, N]) )),
    medir_tempo.

% medir_tempo: tempo de execução (CPU) de 100.000 consultas de delay_ms/3
medir_tempo :-
    statistics(cputime, T0),
    forall(between(1, 100000, _), delay_ms(120, colcheia, _)),
    statistics(cputime, T1),
    Ms is (T1 - T0) * 1000,
    format("Tempo de execucao: ~3f ms para 100000 consultas~n", [Ms]).
