# ♠️ Proyecto Póker

## ALUMNO

CENDÁN FACUNDO<br>
LEGAJO: 213387

## Descripción

Este proyecto es una implementación del clásico **Póker Cerrado (5-Card Draw)** en Java, diseñado con arquitectura cliente-servidor para jugar en red local.

## Características principales

* **Mazo de 52 cartas:** Utiliza un mazo francés estándar (cuatro palos, del 2 al As), sin comodines.
* **Manos de 5 cartas y descarte:** Soporta partidas de hasta 7 jugadores con fase de descarte e intercambio de cartas.
* **Evaluación de jugadas y Ley de Apertura:** Reconoce todas las combinaciones (desde Carta Alta hasta Escalera Real) con criterios de desempate y regla opcional de apertura.
* **Gestión de apuestas y pozos:** Permite pasar, igualar, apostar/subir, retirarse e ir *all-in*, calculando pozos principales y secundarios según los jugadores elegibles.
* **Sistema de turnos y fases:** Controla la rotación del jugador mano, el orden de turnos, la reapertura ante subidas y la transición entre fases hasta el *showdown*.
* **Arquitectura MVC + Observer con RMI:** Comunicación remota entre servidor y múltiples clientes mediante `ar.edu.unlu.rmimvc`.
* **Doble interfaz de usuario:** Permite jugar desde una interfaz gráfica en JavaFX (con sonido y animaciones visuales) o desde una falsa consola gráfica en Java Swing.
* **Ranking persistente:** Registra y persiste el Top 5 histórico de ganadores mediante serialización en `ranking.dat`.

## Link para acceder al UML

https://github.com/Facundo-Cendan/poker-poo/blob/master/diagrama_de_clases.svg
