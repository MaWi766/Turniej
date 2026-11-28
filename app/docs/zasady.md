Turniej: id, nazwa, dyscyplina, data.
Drużyna: id, tournamentId, nazwa. Nazwa jest unikalna w obrębie turnieju (bez rozróżniania wielkości liter, po przycięciu spacji).
Mecz: id, tournamentId, homeTeamId, awayTeamId, terminarz (data i godzina), boisko, status (ZAPLANOWANY / ROZEGRANY), homeScore?, awayScore?.
Dowolna dyscyplina, możliwa zmiana otrzymywanych punktów za wygranie/przegranie, losowanie każdy-z-każdym
