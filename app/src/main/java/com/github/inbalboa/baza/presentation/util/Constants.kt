package com.github.inbalboa.baza.presentation.util

object Constants {
    const val DEFAULT_MAX_LINES = 3
    const val NAV_ANIMATION_TIME = 300
    const val MIME_TYPE_TEXT = "text/"
    const val LINK = "baza://app"
    // Route id of a note that has not been saved yet
    const val NEW_NOTE_ID = "-1"

    object Preferences {
        const val SEARCH_HISTORY = "SEARCH_HISTORY"
        // `<key> <id>` of the note a new note screen added last, see NoteViewModel
        const val ADDED_NOTE = "ADDED_NOTE"
        const val APP_THEME = "APP_THEME"
        const val APP_COLOR = "APP_COLOR"
        const val PASSWORD = "PASSWORD"
        const val BIOMETRIC_AUTH_ENABLED = "BIOMETRIC_AUTH_ENABLED"
        const val IS_APP_IN_AMOLED_MODE = "IS_APP_IN_AMOLED_MODE"
        const val IS_APP_IN_DARK_MODE = "IS_APP_IN_DARK_MODE"
        const val SHOULD_FOLLOW_SYSTEM = "SHOULD_FOLLOW_SYSTEM"
        const val IS_SWITCH_ACTIVE = "IS_DARK_SWITCH_ACTIVE"
        const val IS_LIST_VIEW = "IS_List_VIEW"
        const val IS_DEFAULT_VIEW_FOR_READING = "IS_DEFAULT_VIEW_FOR_READING"
        const val IS_LINT_ACTIVE = "IS_LINT_ACTIVE"
        const val DATE_FORMATTER = "DATE_FORMATTER"
        const val TIME_FORMATTER = "TIME_FORMATTER"
        const val IS_SCREEN_PROTECTED = "IS_SCREEN_PROTECTED"
        const val FONT_SCALE = "FONT_SCALE"
        const val ENUM_OVERFLOW_STYLE = "ENUM_OVERFLOW_STYLE"
        // Old name kept: renaming the stored key would reset the setting
        const val ENUM_CONTENT_SIZE = "ENUM_WIDGET_SIZE"
        const val ENUM_DISPLAY_MODE = "ENUM_DISPLAY_MODE"
        const val IS_AUTO_SAVE_ENABLED = "IS_AUTO_SAVE_ENABLED"
        const val TITLE_ALIGN = "TITLE_ALIGN"
        const val SHOW_LINE_NUMBERS = "LINE_NUMBERS"
    }

}

val SampleNote = """
    # Markdown Syntax Guide

    ## Headings

    ```
    # Heading 1
    ## Heading 2
    ### Heading 3
    #### Heading 4
    ##### Heading 5
    ###### Heading 6
    ```

    ## Text Formatting

    **Bold text** or __also bold__

    *Italic text* or _also italic_

    ***Bold and italic*** or ___also bold and italic___

    ~~Strikethrough~~

    ==Highlighted text==

    ## Lists

    ### Unordered Lists

    * Item 1
    * Item 2
        + Nested item 2.1
        + Nested item 2.2
            - Deeply nested item
    * Item 3

    ### Ordered Lists

    1. First item
    2. Second item
        1. Nested numbered item
        2. Another nested item
    3. Third item

    ### Task Lists

    - [x] Completed task
    - [ ] Incomplete task
    - [ ] Another task
        - [x] Nested completed subtask
        - [ ] Nested incomplete subtask
    - [x] One more completed task

    ## Links

    [Baza](https://github.com/inbalboa/baza-android)

    ## Images

    ![Kotlin](https://kotlinlang.org/docs/images/mascot-in-action.png)

    ## Blockquotes

    > This is a blockquote
    >
    > It can span multiple lines
    >
    > > Nested blockquotes are also possible

    ## Code

    Inline `code` with backticks

    ```kotlin
    fun createConfetti() {
        val colors = listOf("🔴", "🟠", "🟡", "🟢", "🔵", "🟣")
        repeat(20) {
            val color = colors.random()
            val position = (1..80).random()
            println(" ".repeat(position) + color)
            Thread.sleep(50)
        }
        println("🎉 Surprise! 🎉")
    }
    ```

    ## Diagrams with Mermaid

    Here is one mermaid diagram:

    ```mermaid
    graph TD
    A[Client] --> B[Load Balancer]
    B --> C[Server1]
    B --> D[Server2]
    ```

    And here is another:

    ```mermaid
    quadrantChart
        title Reach and engagement of campaigns
        x-axis Low Reach --> High Reach
        y-axis Low Engagement --> High Engagement
        quadrant-1 We should expand
        quadrant-2 Need to promote
        quadrant-3 Re-evaluate
        quadrant-4 May be improved
        Campaign A: [0.3, 0.6]
        Campaign B: [0.45, 0.23]
        Campaign C: [0.57, 0.69]
        Campaign D: [0.78, 0.34]
        Campaign E: [0.40, 0.34]
        Campaign F: [0.35, 0.78]
    ```

    ## Tables

    | Header 1 | Header 2 | Header 3 |
    |------------|------------|------------|
    | Cell 1 | Cell 2 | Cell 3 |
    | Cell 4 | Cell 5 | Cell 6 |
    | Cell 7 | Cell 8 | Cell 9 |

    ### Table Alignment

    | Left-aligned | Center-aligned | Right-aligned |
    |:---------------|:-------------------:|---------------:|
    | Left         |     Center     |         Right |
    | Left         |     Center     |         Right |

    ## Horizontal Rule

    ---

    or

    ***

    or

    ___
""".trimIndent()
