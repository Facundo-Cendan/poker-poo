package modelo;

import enums.Palo;
import enums.Valor;
import java.io.Serializable;

public interface ICarta extends Serializable {
    Palo getPalo();
    Valor getValor();
    int getValorNumerico();
}