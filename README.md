# Maze Escape · ES234317
Three-week Swing game for teams of two or three. Open docs/Maze_Escape_Guide.pdf for the assignment. Page 2 shows the UML. The editable diagram is embedded in the standalone LaTeX file.

## Build and run
From this directory, using a JDK 17+ on a graphical desktop:

    javac --release 17 -d out "@sources.txt"
    java -cp out maze.Checks
    java -cp out maze.MazeApp

In an IDE, mark src and test as source and test roots and run maze.MazeApp. Append new Java file paths to sources.txt.

## Audio
The WAV files in `sfx/` provide movement and damage effects, the victory cue, and looping game/result music. The theme stops on a win or blocked move; the result track loops until the player restarts or changes maps.

## Student tasks
A. Maze.neighbours — define legal edges.  
B. GameState.move — apply legal moves and count steps.  
C. BfsFinder.path — discover cells and reconstruct a shortest path.  
D. Design and playtest one small improvement.

The starter renders a board and handles input. Movement and hints await the student implementations. After each change, recompile and run:

    java -cp out maze.Checks milestones

This intentionally stops at the first unfinished contract. Extend the checks with the guide's cases.

## Instructor distribution
Upload the contents of the extracted maze-escape directory to a GitHub repository root. The handout compiles with pdfLaTeX.
