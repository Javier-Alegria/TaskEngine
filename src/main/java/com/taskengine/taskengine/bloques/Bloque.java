package com.taskengine.taskengine.bloques;

import java.util.ArrayList;
import java.util.List;

public class Bloque {
    public enum Estado {
        EN_ESPERA("En espera"),
        EJECUTANDO("Ejecutando"),
        FINALIZADO("Finalizado"),
        ERROR("Error"),
        CANCELADO("Cancelado");

        private final String texto;

        Estado(String texto) {
            this.texto = texto;
        }

        @Override
        public String toString() {
            return texto;
        }
    }

    //No cambian
    private final int numero;
    private final int inicio;
    private final int fin;

    // Los escribe el hilo que procesa el bloque y los lee el monitor volatile garantiza que el monitor vea el último valor que escribió el otro hilo
    private volatile Estado estado = Estado.EN_ESPERA;
    private volatile String nombreHilo;
    private volatile int prioridad;
    private volatile int primos;
    private volatile long duracionNs;


    public Bloque(int numero, int inicio, int fin) {
        this.numero = numero;
        this.inicio = inicio;
        this.fin = fin;
    }

    /**
     * Comprueba si un número en específico es primo
     * @param n Número a comprobar
     * @return True si es primo | False si no es primo
     */
    public static boolean esPrimo(int n){
        boolean esPrimo = true;

        int i = 2;
        while (esPrimo && i < n){
            if (n % i == 0){
                esPrimo = false;
            }
            i++;
        }
        return esPrimo;
    }

    /**
    * Entre 2 y N hay N - 1 números
    * Divide esa cantidad entre los bloques: el cociente es el tamaño base, y el resto indica cuántos de los primeros bloques llevan un número más
    * Cada bloque empieza en el fin del anterior + 1
     */
    public static List<Bloque> dividir(int n, int numBloques){
        List<Bloque> bloques = new ArrayList<>();
        int cantidad = n - 1;
        int tamanioBase = cantidad /  numBloques;
        int resto = cantidad % numBloques;

        int inicio = 2;
        for (int i = 0; i < numBloques; i++) {
            int tamanio = tamanioBase;
            if (i < resto) tamanio++; // los primeros bloques se repartiran el resto

            int fin = inicio + tamanio -1;

            bloques.add(new Bloque(i + 1, inicio, fin));

            inicio = fin + 1; // el siguiente bloque empezara donde el anterior halla terminado
        }

        return bloques;
    }

    public void procesar(){
        nombreHilo = Thread.currentThread().getName();
        prioridad = Thread.currentThread().getPriority();
        long inicioNs = System.nanoTime();
        estado = Estado.EJECUTANDO;

        int totalPrimos = 0;
        int i = inicio;
        while (i <= fin && !Thread.currentThread().isInterrupted() ){
            if (esPrimo(i)) totalPrimos++;
            i++;
        }
        primos =  totalPrimos;
        duracionNs = System.nanoTime() - inicioNs;

        if (i == fin+1) estado = Estado.FINALIZADO;
        else estado = Estado.CANCELADO;
    }



    public Estado getEstado() {
        return estado;
    }

    public String getNombreHilo() {
        return nombreHilo;
    }

    public int getPrioridad() {
        return prioridad;
    }

    public int getPrimos() {
        return primos;
    }

    public long getDuracionNs() {
        return duracionNs;
    }

    public int getNumero() {
        return numero;
    }

    public int getInicio() {
        return inicio;
    }

    public int getFin() {
        return fin;
    }
}
