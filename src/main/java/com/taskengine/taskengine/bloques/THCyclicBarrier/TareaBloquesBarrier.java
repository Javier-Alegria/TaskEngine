package com.taskengine.taskengine.bloques.THCyclicBarrier;

import com.taskengine.taskengine.bloques.Bloque;

import java.util.List;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;

public class TareaBloquesBarrier implements Runnable{
    private final List<Bloque> bloques;
    private final CyclicBarrier barrera;
    private final int rondas;

    public TareaBloquesBarrier(List<Bloque> bloques, CyclicBarrier barrera, int rondas) {
        this.bloques = bloques;
        this.barrera = barrera;
        this.rondas = rondas;
    }

    @Override
    public void run() {
        try {
            for (int i = 0; i < rondas; i++) {
                if (i < bloques.size()) {
                    bloques.get(i).procesar();
                }

                // Aunque no tenga bloque, el hilo tiene que llegar a la barrera
                barrera.await();
            }
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        } catch (BrokenBarrierException be) {
            System.out.println("La barrera se ha roto.");
        }
    }
}
