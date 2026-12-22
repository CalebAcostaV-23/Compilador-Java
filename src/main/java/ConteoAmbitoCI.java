public class ConteoAmbitoCI {
    private final int ambito;

    // Temporales
    public int tBin;
    public int tDec;
    public int tOct;
    public int tHex;
    public int tReal;
    public int tExp;
    public int tCadena;
    public int tBoolean;
    public int arr;
    public int call;
    public int asig;        // Columna '='
    public int opRel;
    public int opeLog;
    public int operArit;
    public int opTurno;
    public int jf;
    public int jmp;

    // Etiquetas
    public int ifE;
    public int forE;
    public int doE;
    public int whiE;
    public int switchE;
    public int def;
    public int main;

    public ConteoAmbitoCI(int ambito) {
        this.ambito = ambito;
    }

    public int getAmbito() {
        return ambito;
    }

    public void acumular(ConteoAmbitoCI otro) {
        if (otro == null) return;
        this.tBin += otro.tBin;
        this.tDec += otro.tDec;
        this.tOct += otro.tOct;
        this.tHex += otro.tHex;
        this.tReal += otro.tReal;
        this.tExp += otro.tExp;
        this.tCadena += otro.tCadena;
        this.tBoolean += otro.tBoolean;
        this.arr += otro.arr;
        this.call += otro.call;
        this.asig += otro.asig;
        this.opRel += otro.opRel;
        this.opeLog += otro.opeLog;
        this.operArit += otro.operArit;
        this.opTurno += otro.opTurno;
        this.jf += otro.jf;
        this.jmp += otro.jmp;

        this.ifE += otro.ifE;
        this.forE += otro.forE;
        this.doE += otro.doE;
        this.whiE += otro.whiE;
        this.switchE += otro.switchE;
        this.def += otro.def;
        this.main += otro.main;
    }

    public int[] toArray() {
        return new int[] {
            tBin, tDec, tOct, tHex, tReal, tExp, tCadena, tBoolean,
            arr, call, asig, opRel, opeLog, operArit, opTurno, jf, jmp,
            ifE, forE, doE, whiE, switchE, def, main
        };
    }
}
