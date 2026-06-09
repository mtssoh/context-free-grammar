void main() throws IOException {
  Cfg grammar = fileParser.parse("grammar");
  var scanner = new Scanner(System.in);
  while(scanner.hasNextLine())
    System.out.println(grammar.Evaluate(scanner.nextLine().strip())); 

  scanner.close();
}

