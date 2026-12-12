/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */

private class Element(val name: String) {
  fun nameIs(name: String?): Boolean = this.name == name
}

private fun findElement(elements: ArrayList<Element?>, name: String?): Element? {
  for (index in elements.indices.reversed()) {
    val element: Element? = elements[index]
    if (element == null) {
      break
    } else if (element.nameIs(name)) {
      return element
    }
  }
  return null
}

fun main() {
  check(findElement(arrayListOf(null), "a") == null)
  println("PASS")
}
