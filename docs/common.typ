#let doc-style(doc) = [
    #set page(paper: "a4", numbering: "1")
    #set text(font: "New Computer Modern", lang: "ru")
    #set par(justify: true)
    #set heading(numbering: "1.")
    #set quote(block: true)
    #doc
]
#let title(t) = [
    #set text(size: 24pt)
    #set par(justify: false)
    #t
    #v(1em)
]
