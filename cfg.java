import java.util.*;
import java.util.stream.IntStream;
import java.util.stream.Stream;

sealed interface Symbol permits Terminal, NonTerminal, Epsilon {
  static char EPSILON = '#';
  default public boolean isTerminal(){
    return this instanceof Terminal;
  }
  static Symbol of(char c){
    if (c == EPSILON) return new Epsilon();
    return Character.isUpperCase(c) ? new NonTerminal(c) : new Terminal(c);
  }
}

record Cfg(
  Set<Terminal> terminalSet,
  Set<NonTerminal> nonTerminalSet,
  List<Production> productions,
  NonTerminal startSymbol
){
  private int cotaMax(List<Symbol> input){
    return input.size() + productions().stream()
      .mapToInt(s -> s.consecuence().size())
      .sum();
  } /* idea de claude, CFG reducida pero no se me ocurre mejor idea */

  private List<Symbol> ParseToTerminalSymb(String input){
    return input.chars()
      .mapToObj(t -> (Symbol) new Terminal((char) t))
      .toList();
  }

  public boolean Evaluate(String input){
    var symbols = ParseToTerminalSymb(input);
    return EvaluateRecurse(symbols, cotaMax(symbols));
  }

  public boolean EvaluateRecurse(List<Symbol> input, int cotaMax){
    if (input.equals(List.of(startSymbol))) return true;

    for (var prod: productions){
      var stackReplace = prod.posibleReplaces(input);
      while(!stackReplace.isEmpty()){
        var replace =
          new NonTerminalReplace(prod.predicate(), stackReplace.pop());
        var replaced = replace.replaceSymbols(input);
        if(replaced.size() <= cotaMax && EvaluateRecurse(replaced, cotaMax)) return true;
      }  
    }

    return false;
  }

}

record Terminal(char terminal) implements Symbol {}
record NonTerminal(char nonTerminal) implements Symbol {}
record Epsilon() implements Symbol {}
record Production(NonTerminal predicate, List<Symbol> consecuence){
  private boolean hasEpsilonProd(){
    return consecuence().stream()
      .anyMatch(s -> s instanceof Epsilon);
  }

  static public Production parseLine(String line){
    var parts = line.split(" -> ");
    var predicate = new NonTerminal(parts[0].strip().charAt(0));
    var consecuence = parts[1].strip().chars()
      .mapToObj(c -> Symbol.of((char) c)).toList();
    return new Production(predicate, consecuence);
  }

  public Stack<ReplaceRange> posibleReplaces(List<Symbol> input){
    var stack = new Stack<ReplaceRange>();
    if (hasEpsilonProd())
      IntStream.rangeClosed(0, input.size())
      .forEach(i -> stack.push(new ReplaceRange(i, i)));

    var inputCopy = new ArrayList<>(input);
    int offset = 0;
    while(!inputCopy.isEmpty()){
      int idx = Collections.indexOfSubList(inputCopy, consecuence());
      if (idx == -1) break;
      stack.push(new ReplaceRange(idx + offset, idx + offset + consecuence().size()));
      offset += idx + 1;
      inputCopy = new ArrayList<>(inputCopy.subList(idx + 1, inputCopy.size()));
    }
    return stack;
  }
}
record ReplaceRange(int begin, int end){
  public boolean isEpsilonReplace(){
    return begin() == end();    
  }

  public int epsilonIndex(){
    if (isEpsilonReplace()) return begin();
    else return -1; /* prohibido usar si no es epsilonReplace */ 
  }
} /* Rango Exclusivo */
record NonTerminalReplace(NonTerminal nonTerminal, ReplaceRange replaceRange){
  public List<Symbol> replaceSymbols(List<Symbol> symbols){
    var symbolsCopy = new ArrayList<>(symbols); /* copia por si acaso */

    if (replaceRange.isEpsilonReplace())
      return Stream.of(
        symbolsCopy.subList(0, replaceRange().epsilonIndex()).stream(),
        Stream.of((Symbol) nonTerminal()),
        symbolsCopy.subList(replaceRange().epsilonIndex(), symbols.size()).stream()
      )
      .flatMap(s -> s).toList();
    else 
      return Stream.of(
        symbolsCopy.subList(0, replaceRange().begin()).stream(),
        Stream.of((Symbol) nonTerminal()),
        symbolsCopy.subList(replaceRange().end(), symbolsCopy.size()).stream()
      )
      .flatMap(s -> s).toList();
    
  }
}

record Pair<T>(T first, T second){}
