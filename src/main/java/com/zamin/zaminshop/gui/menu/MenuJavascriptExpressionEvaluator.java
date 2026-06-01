package com.zamin.zaminshop.gui.menu;

import java.util.ArrayList;
import java.util.List;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;

final class MenuJavascriptExpressionEvaluator {
   boolean evaluate(String expression) {
      if (expression == null || expression.trim().isEmpty()) {
         return false;
      }

      Boolean scriptResult = this.tryScriptEngine(expression);
      return scriptResult != null ? scriptResult : new Parser(expression).parse();
   }

   private Boolean tryScriptEngine(String expression) {
      try {
         ScriptEngine engine = new ScriptEngineManager().getEngineByName("JavaScript");
         if (engine == null) {
            return null;
         }

         Object value = engine.eval(expression);
         return value instanceof Boolean ? (Boolean) value : null;
      } catch (ScriptException | RuntimeException ignored) {
         return null;
      }
   }

   private static final class Parser {
      private final List<Token> tokens;
      private int index;

      private Parser(String expression) {
         this.tokens = tokenize(expression);
      }

      private boolean parse() {
         if (this.tokens.isEmpty()) {
            return false;
         }

         boolean result = this.parseOr();
         return result && this.current().type == TokenType.END || !result && this.current().type == TokenType.END ? result : false;
      }

      private boolean parseOr() {
         boolean value = this.parseAnd();
         while (this.match(TokenType.OR)) {
            value = value || this.parseAnd();
         }
         return value;
      }

      private boolean parseAnd() {
         boolean value = this.parseUnary();
         while (this.match(TokenType.AND)) {
            value = value && this.parseUnary();
         }
         return value;
      }

      private boolean parseUnary() {
         if (this.match(TokenType.NOT)) {
            return !this.parseUnary();
         }

         if (this.match(TokenType.LEFT_PAREN)) {
            boolean value = this.parseOr();
            if (!this.match(TokenType.RIGHT_PAREN)) {
               return false;
            }
            return value;
         }

         Value left = this.parseValue();
         TokenType comparator = this.current().type;
         if (isComparator(comparator)) {
            this.index++;
            Value right = this.parseValue();
            return compare(left, right, comparator);
         }

         return left.asBoolean();
      }

      private Value parseValue() {
         Token token = this.current();
         if (token.type == TokenType.STRING || token.type == TokenType.IDENTIFIER || token.type == TokenType.NUMBER) {
            this.index++;
            return Value.of(token.text);
         }

         return Value.of("");
      }

      private boolean match(TokenType type) {
         if (this.current().type != type) {
            return false;
         }

         this.index++;
         return true;
      }

      private Token current() {
         return this.tokens.get(Math.min(this.index, this.tokens.size() - 1));
      }

      private static boolean isComparator(TokenType type) {
         return type == TokenType.EQUALS
            || type == TokenType.NOT_EQUALS
            || type == TokenType.GREATER
            || type == TokenType.GREATER_OR_EQUALS
            || type == TokenType.LESS
            || type == TokenType.LESS_OR_EQUALS;
      }

      private static boolean compare(Value left, Value right, TokenType comparator) {
         Double leftNumber = left.asNumber();
         Double rightNumber = right.asNumber();
         if (leftNumber != null && rightNumber != null) {
            switch (comparator) {
               case GREATER:
                  return leftNumber > rightNumber;
               case GREATER_OR_EQUALS:
                  return leftNumber >= rightNumber;
               case LESS:
                  return leftNumber < rightNumber;
               case LESS_OR_EQUALS:
                  return leftNumber <= rightNumber;
               case EQUALS:
                  return leftNumber.doubleValue() == rightNumber.doubleValue();
               case NOT_EQUALS:
                  return leftNumber.doubleValue() != rightNumber.doubleValue();
               default:
                  return false;
            }
         }

         switch (comparator) {
            case EQUALS:
               return left.raw.equals(right.raw);
            case NOT_EQUALS:
               return !left.raw.equals(right.raw);
            default:
               return false;
         }
      }

      private static List<Token> tokenize(String expression) {
         List<Token> tokens = new ArrayList<>();
         int length = expression.length();
         int cursor = 0;
         while (cursor < length) {
            char current = expression.charAt(cursor);
            if (Character.isWhitespace(current)) {
               cursor++;
               continue;
            }

            if (current == '(') {
               tokens.add(new Token(TokenType.LEFT_PAREN, "("));
               cursor++;
               continue;
            }

            if (current == ')') {
               tokens.add(new Token(TokenType.RIGHT_PAREN, ")"));
               cursor++;
               continue;
            }

            if (current == '&' && cursor + 1 < length && expression.charAt(cursor + 1) == '&') {
               tokens.add(new Token(TokenType.AND, "&&"));
               cursor += 2;
               continue;
            }

            if (current == '|' && cursor + 1 < length && expression.charAt(cursor + 1) == '|') {
               tokens.add(new Token(TokenType.OR, "||"));
               cursor += 2;
               continue;
            }

            if (current == '!' && cursor + 1 < length && expression.charAt(cursor + 1) == '=') {
               tokens.add(new Token(TokenType.NOT_EQUALS, "!="));
               cursor += 2;
               continue;
            }

            if (current == '=') {
               if (cursor + 1 < length && expression.charAt(cursor + 1) == '=') {
                  tokens.add(new Token(TokenType.EQUALS, "=="));
                  cursor += 2;
                  continue;
               }
            }

            if (current == '>') {
               if (cursor + 1 < length && expression.charAt(cursor + 1) == '=') {
                  tokens.add(new Token(TokenType.GREATER_OR_EQUALS, ">="));
                  cursor += 2;
               } else {
                  tokens.add(new Token(TokenType.GREATER, ">"));
                  cursor++;
               }
               continue;
            }

            if (current == '<') {
               if (cursor + 1 < length && expression.charAt(cursor + 1) == '=') {
                  tokens.add(new Token(TokenType.LESS_OR_EQUALS, "<="));
                  cursor += 2;
               } else {
                  tokens.add(new Token(TokenType.LESS, "<"));
                  cursor++;
               }
               continue;
            }

            if (current == '!') {
               tokens.add(new Token(TokenType.NOT, "!"));
               cursor++;
               continue;
            }

            if (current == '\'' || current == '"') {
               int end = cursor + 1;
               while (end < length && expression.charAt(end) != current) {
                  end++;
               }
               if (end >= length) {
                  return endToken(tokens);
               }
               tokens.add(new Token(TokenType.STRING, expression.substring(cursor + 1, end)));
               cursor = end + 1;
               continue;
            }

            int end = cursor;
            while (end < length && !Character.isWhitespace(expression.charAt(end)) && "()&|!<>=\'\"".indexOf(expression.charAt(end)) < 0) {
               end++;
            }
            String raw = expression.substring(cursor, end);
            tokens.add(new Token(isNumber(raw) ? TokenType.NUMBER : TokenType.IDENTIFIER, raw));
            cursor = end;
         }

         return endToken(tokens);
      }

      private static List<Token> endToken(List<Token> tokens) {
         tokens.add(new Token(TokenType.END, ""));
         return tokens;
      }

      private static boolean isNumber(String value) {
         try {
            Double.parseDouble(value);
            return true;
         } catch (NumberFormatException ignored) {
            return false;
         }
      }
   }

   private enum TokenType {
      IDENTIFIER,
      STRING,
      NUMBER,
      LEFT_PAREN,
      RIGHT_PAREN,
      AND,
      OR,
      NOT,
      EQUALS,
      NOT_EQUALS,
      GREATER,
      GREATER_OR_EQUALS,
      LESS,
      LESS_OR_EQUALS,
      END
   }

   private static final class Token {
      private final TokenType type;
      private final String text;

      private Token(TokenType type, String text) {
         this.type = type;
         this.text = text;
      }
   }

   private static final class Value {
      private final String raw;

      private Value(String raw) {
         this.raw = raw == null ? "" : raw;
      }

      private static Value of(String raw) {
         return new Value(raw);
      }

      private Double asNumber() {
         try {
            return Double.parseDouble(this.raw);
         } catch (NumberFormatException ignored) {
            return null;
         }
      }

      private boolean asBoolean() {
         if ("true".equalsIgnoreCase(this.raw)) {
            return true;
         }
         if ("false".equalsIgnoreCase(this.raw)) {
            return false;
         }

         Double number = this.asNumber();
         if (number != null) {
            return number != 0.0D;
         }

         return !this.raw.isEmpty();
      }
   }
}
