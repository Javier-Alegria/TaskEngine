package com.taskengine.taskengine.bloques.ThreadRunnable;

import com.taskengine.taskengine.bloques.Bloque;

import java.util.ArrayList;
import java.util.List;

// Lo que hace cada hilo
public class TareaBloques implements Runnable{

    private final List<Bloque> bloques = new ArrayList<>();   // solo los suyos

    private volatile Bloque bloqueActual;      // null si no esta procesando ninguno
    private volatile int resultadoParcial;
    private volatile long duracionNs;

    public void agregarBloque(Bloque b) {
        bloques.add(b);
    }

    @Override
    public void run() {
        int primosBloque = 0;
        long inicioNs = System.nanoTime();

        for (Bloque b : bloques){
            bloqueActual = b;
            b.procesar();
            primosBloque += b.getPrimos();
        }
        resultadoParcial = primosBloque;
        duracionNs = System.nanoTime() - inicioNs;
        bloqueActual = null;
    }

    public Bloque getBloqueActual() {
        return bloqueActual;
    }

    public int getResultadoParcial() {
        return resultadoParcial;
    }

    public long getDuracionNs() {
        return duracionNs;
    }
}
