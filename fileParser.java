import java.io.IOException;
import java.nio.file.*;
import java.util.stream.Collectors;
record fileParser(){
  public static Cfg parse(String filename) throws IOException {
    var lines = Files.readAllLines(Path.of(filename));
    var prods = lines.stream()
      .map(Production::parseLine)
      .toList();
    var nonTermSet = prods.stream()
      .map(s -> s.predicate())
      .collect(Collectors.toSet());

    var termSet = prods.stream()
      .flatMap(s -> s.consecuence().stream()
          .filter(Symbol::isTerminal))
      .map(Terminal.class::cast)
      .collect(Collectors.toSet());

    var startNonTerminal = new NonTerminal('S');    
    return new Cfg(
      termSet,
      nonTermSet,
      prods,
      startNonTerminal
    );
  }

  
}
