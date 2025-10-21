package me.reckter.aoc.compiler

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class TypeCheckerTest {

    @Test
    fun `should correctly type variable assignment`() {
        val input = """
            val test: int = 3 * 5
        """.trimIndent()

        val token = Tokenizer.tokenize(input)

        val ast = Parser.parse(token)

        TypeChecker.checkType(ast)
    }

    @Test
    fun `should correctly find type error assignment`() {
        val input = """
            val test: int = 3 < 5
        """.trimIndent()

        val token = Tokenizer.tokenize(input)

        val ast = Parser.parse(token)

        assertThrows<TypeChecker.TypeException>("Should throw an Exception") {
            TypeChecker.checkType(ast)
        }
    }

    @Test
    fun `should correctly type function definition`() {
        val input = """
            val test: bool = function(5)
            
            fun function(a: int): bool {
                if(a > 5) {
                    return a > 6
                } else {
                    return a == 1
                }
            }
            
        """.trimIndent()

        val token = Tokenizer.tokenize(input)

        val ast = Parser.parse(token)

        TypeChecker.checkType(ast)
    }

    @Test
    fun `should detect illegal boolean and int operaation`() {
        val input = """
            val a: bool = 5 > 6
            val test: bool = 6 & a  
        """.trimIndent()

        val token = Tokenizer.tokenize(input)

        val ast = Parser.parse(token)

        assertThrows<TypeChecker.TypeException>("Should throw an Exception") {
            TypeChecker.checkType(ast)
        }
    }

    @Test
    fun `should correctly type arrays`() {
        val input = """
            val a: int[] = Array(5)
        """.trimIndent()

        val token = Tokenizer.tokenize(input)

        val ast = Parser.parse(token)

        TypeChecker.checkType(ast)
    }

    @Test
    fun `should correctly type functionPointer`() {
        val input = """
            fun test(a: int[], map: (int) -> int): int[] {
                val length = lengthOfArray(a)
                val i = 0
                val out: int[] = Array(length)
                while(i < length) {
                    out[i] = map(a[i])
                    i = i + 1
                }
                return out
            }
        """.trimIndent()

        val token = Tokenizer.tokenize(input)

        val ast = Parser.parse(token)

        TypeChecker.checkType(ast)
    }

    @Test
    fun `should require a return statement for a function`() {
        val input = """
            fun function(a: int): bool {
            }
        """.trimIndent()

        val token = Tokenizer.tokenize(input)

        val ast = Parser.parse(token)

        assertThrows<TypeChecker.TypeException>("Should throw an type error") {
            TypeChecker.checkType(ast)
        }
    }

    @Test
    fun `should correctly type functionDefinitions, that return functions`() {
        val input = """
            val a: (int, bool) -> (int) -> bool = function
            fun function(a: int, b: bool): (int) -> bool {
                return otherFunction
            }
            
            fun otherFunction(a: int): bool {
                return bool(1)
             }
        """.trimIndent()

        val token = Tokenizer.tokenize(input)

        val ast = Parser.parse(token)

        TypeChecker.checkType(ast)
    }

    @Test
    fun `should correctly type boolean primitives`() {
        val input = """
            val a : bool = true
            val b: bool = a & false
            output(int(b))
        """.trimIndent()

        val token = Tokenizer.tokenize(input)

        val ast = Parser.parse(token)

        TypeChecker.checkType(ast)
    }
}
