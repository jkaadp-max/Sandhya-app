package com.sandhyaseekho.app

import java.text.DecimalFormat
import java.util.Locale

/** Offline Hindi tutor for common school-level maths questions. */
object MathTutor {
    private val number = "-?\\d+(?:\\.\\d+)?"
    private val fmt = DecimalFormat("0.####")

    fun answer(message: String): String {
        val q = message.trim().lowercase(Locale.ROOT)
        if (q.isBlank()) return "कृपया गणित का सवाल लिखें या बोलें।"
        if (q.contains("नमस्ते") || q.contains("नमस्कार") || q == "hi" || q.contains("hello"))
            return "नमस्ते! अपना गणित का सवाल पूछिए। मैं उसे चरण-दर-चरण समझाऊँगी।"
        if (q.contains("who are you") || q.contains("your name") || q.contains("तुम कौन") || q.contains("तुम्हारा नाम"))
            return "मैं संध्या एआई हूँ। मैं बुनियादी गणित के सवाल हल करने और उनके चरण समझाने में मदद करती हूँ।"

        Regex("($number)\\s*(?:%|percent|प्रतिशत)\\s*(?:of|का)?\\s*($number)").find(q)?.let {
            val p = it.groupValues[1].toDouble()
            val n = it.groupValues[2].toDouble()
            return "चरण 1: प्रतिशत को 100 से भाग दें: $p ÷ 100।\nचरण 2: उत्तर को $n से गुणा करें।\nइसलिए $p% of $n = ${fmt.format(p * n / 100.0)}।"
        }
        Regex("($number)\\s+का\\s+($number)\\s*प्रतिशत").find(q)?.let {
            val n = it.groupValues[1].toDouble()
            val p = it.groupValues[2].toDouble()
            return "प्रतिशत निकालने का तरीका: संख्या × प्रतिशत ÷ 100।\n$n × $p ÷ 100 = ${fmt.format(n * p / 100.0)}।"
        }

        Regex("^\\s*($number)\\s*x\\s*([+-])\\s*($number)\\s*=\\s*($number)\\s*[?।]?\\s*$").find(q)?.let {
            val a = it.groupValues[1].toDouble()
            val sign = it.groupValues[2]
            val b = it.groupValues[3].toDouble()
            val c = it.groupValues[4].toDouble()
            if (a == 0.0) return "इस समीकरण में x का गुणांक शून्य है, इसलिए x का निश्चित मान नहीं निकलेगा।"
            val adjusted = if (sign == "+") c - b else c + b
            return "समीकरण: ${it.value}\nचरण 1: स्थिर संख्या को दूसरी ओर ले जाएँ।\nचरण 2: ${fmt.format(adjusted)} को ${fmt.format(a)} से भाग दें।\nइसलिए x = ${fmt.format(adjusted / a)}।"
        }

        val arithmetic = Regex("($number)\\s*([+×x*/÷−-])\\s*($number)").find(q)
        if (arithmetic != null) {
            val a = arithmetic.groupValues[1].toDouble()
            val op = arithmetic.groupValues[2]
            val b = arithmetic.groupValues[3].toDouble()
            val result = when (op) {
                "+" -> a + b
                "-", "−" -> a - b
                "×", "x" -> a * b
                "/", "÷" -> if (b == 0.0) return "शून्य से भाग नहीं दिया जा सकता।" else a / b
                else -> return explainTopic(q)
            }
            val explanation = when (op) {
                "+" -> "जोड़ में दोनों संख्याओं को मिलाते हैं: $a + $b।"
                "-", "−" -> "घटाव में दूसरी संख्या पहली संख्या से घटाते हैं: $a − $b।"
                "×", "x" -> "गुणा बार-बार जोड़ने के बराबर है: $a × $b।"
                else -> "भाग में देखते हैं कि $b, $a में कितनी बार आता है: $a ÷ $b।"
            }
            return "$explanation\nगणना: ${fmt.format(a)} $op ${fmt.format(b)} = ${fmt.format(result)}।"
        }
        return explainTopic(q)
    }

    private fun explainTopic(q: String): String = when {
        q.contains("fraction") || q.contains("भिन्न") ->
            "भिन्न किसी पूरी वस्तु के बराबर हिस्से को दिखाती है। जैसे 1/2 का अर्थ दो बराबर हिस्सों में से एक हिस्सा है। जोड़ या घटाव में पहले हर समान करें; फिर अंश जोड़ें या घटाएँ।"
        q.contains("decimal") || q.contains("दशमलव") ->
            "दशमलव में बिंदु के बाद दसवाँ, सौवाँ और हज़ारवाँ स्थान होता है। जोड़ते या घटाते समय दशमलव बिंदुओं को एक सीध में रखें।"
        q.contains("ratio") || q.contains("अनुपात") ->
            "अनुपात दो मात्राओं की तुलना है। उदाहरण: 2:3 का अर्थ पहली मात्रा के 2 हिस्से और दूसरी मात्रा के 3 हिस्से हैं।"
        q.contains("average") || q.contains("औसत") ->
            "औसत = सभी संख्याओं का योग ÷ संख्याओं की कुल संख्या। पहले सभी संख्याएँ जोड़ें, फिर उनकी गिनती से भाग दें।"
        q.contains("area") || q.contains("क्षेत्रफल") ->
            "क्षेत्रफल किसी समतल आकृति के अंदर की जगह है। आयत: लंबाई × चौड़ाई। वर्ग: भुजा × भुजा। त्रिभुज: ½ × आधार × ऊँचाई।"
        q.contains("perimeter") || q.contains("परिमाप") ->
            "परिमाप किसी आकृति की बाहरी सीमा की कुल लंबाई है। आयत: 2 × (लंबाई + चौड़ाई)। वर्ग: 4 × भुजा।"
        q.contains("triangle") || q.contains("त्रिभुज") ->
            "त्रिभुज की तीन भुजाएँ और तीन कोण होते हैं। उसके तीनों अंदरूनी कोणों का योग 180° होता है। क्षेत्रफल = ½ × आधार × ऊँचाई।"
        q.contains("circle") || q.contains("वृत्त") || q.contains("radius") || q.contains("त्रिज्या") ->
            "वृत्त की त्रिज्या केंद्र से किनारे तक की दूरी है। व्यास = 2 × त्रिज्या। परिधि = 2πr और क्षेत्रफल = πr²।"
        q.contains("algebra") || q.contains("बीजगणित") || q.contains("equation") || q.contains("समीकरण") ->
            "बीजगणित में अक्षर अज्ञात संख्या को दर्शाते हैं। समीकरण हल करने के लिए दोनों तरफ समान क्रिया करें। उदाहरण: x + 3 = 8, इसलिए x = 8 − 3 = 5।"
        q.contains("division") || q.contains("divide") || q.contains("भाग") ->
            "भाग का अर्थ किसी संख्या को बराबर समूहों में बाँटना है। उदाहरण: 12 ÷ 3 = 4, क्योंकि 3 के चार समूह मिलकर 12 होते हैं।"
        q.contains("multiplication") || q.contains("multiply") || q.contains("गुणा") ->
            "गुणा बार-बार जोड़ने का छोटा तरीका है। उदाहरण: 4 × 3 = 4 + 4 + 4 = 12।"
        q.contains("subtraction") || q.contains("subtract") || q.contains("घटाव") || q.contains("घटाना") ->
            "घटाव का अर्थ किसी संख्या में से दूसरी संख्या कम करना है। उदाहरण: 9 − 4 = 5।"
        q.contains("addition") || q.contains("add") || q.contains("जोड़") ->
            "जोड़ में संख्याओं को मिलाते हैं। उदाहरण: 7 + 5 = 12। इकाई, दहाई और सैकड़े के स्थान का ध्यान रखें।"
        q.contains("help") || q.contains("मदद") || q.contains("सहायता") ->
            "आप जोड़, घटाव, गुणा, भाग, भिन्न, दशमलव, प्रतिशत, अनुपात, औसत, सरल समीकरण और ज्यामिति के सवाल पूछ सकते हैं। सवाल में संख्याएँ भी लिखें, जैसे 25 का 20 प्रतिशत या 12 ÷ 3।"
        else ->
            "मैं सामान्य स्कूल-स्तर के गणित के कई सवाल ऑफलाइन हल कर सकती हूँ। सवाल संख्याओं और चिन्हों के साथ लिखें, जैसे 24 ÷ 6, 15% of 200 या 2x + 3 = 11। कठिन या अलग तरह के सवाल के लिए अभी ऑनलाइन एआई सेवा जुड़ी नहीं है।"
    }
}
