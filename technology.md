# 🚀 Technologies Used in EduSync

Welcome to the behind-the-scenes look at **EduSync**! 

If you are wondering how this entire application was built, you are in the right place. We used several powerful, but easy-to-understand tools and ideas. Let's break them down so even a beginner can understand them!

---

## ☕ 1. Core Java
**What is it?** 
Java is the main programming language used to write this entire application. Think of Java as the "brain" or the "grammar" we used to tell the computer exactly what to do.

**Why did we use it?** 
Java is famous for its "Write Once, Run Anywhere" rule. This means the code we write on a Windows computer can also run smoothly on a Mac or a Linux computer without needing to change anything. It also handles heavy tasks really well, making it perfect for a chat app where lots of things happen at once.

---

## 🎨 2. Java Swing (Graphical User Interface)
**What is it?** 
Imagine a house. Core Java is the bricks and cement, but **Swing** is the paint, the windows, and the doors. Swing is a built-in toolkit in Java used to create the graphical parts of the app—like buttons you click, text boxes where you type your username, and the dark-themed chat panels you look at.

**How does it work?**
Whenever you see the login window popping up or a new chat tab opening, it's Java Swing working hard to draw those shapes, colors, and shadows on your screen. We customized it to look modern and professional, rather than like an old 90s computer program!

---

## 🔌 3. TCP Sockets (Networking)
**What is it?** 
How does a message go from your computer to your friend's computer? The answer is **Sockets**. 
Imagine Sockets as invisible telephone wires connecting computers together. **TCP** (Transmission Control Protocol) is the rulebook that guarantees no message gets lost on the way. If you send "Hello", TCP makes sure it arrives as "Hello" and not "Hlo" or gets dropped completely.

**How does it work here?**
- We have a **Server Socket** (the main telephone operator waiting for calls).
- We have **Client Sockets** (the individual phones).
When a student opens the app, their client socket "calls" the server. Once connected, they can talk to anyone else connected to that same server!

---

## 🧵 4. Multithreading
**What is it?** 
Imagine a chef in a kitchen. If the chef does one thing at a time (chop onions, then boil water, then cook meat), it takes forever. But what if the chef had 10 hands and could do all those things *at the exact same time*? That’s what **Multithreading** does for a computer. It allows the program to split into multiple "threads" (mini-tasks) that run simultaneously.

**Why is it important?** 
If the server didn't use multithreading, it could only talk to one user at a time. If user A was typing a long message, user B would have to wait! By using multithreading, the server gives every single user their own dedicated "mini-chef", meaning 50 kids can all chat at the exact same time with zero lag.

---

## 🗂️ 5. File I/O (Input/Output)
**What is it?** 
This is how the app reads and writes data to the computer's hard drive. "Input" means reading a file, and "Output" means saving a file.

**How is it used in EduSync?**
1. **Chat History**: Whenever you chat, the app takes your messages and saves them into a text folder (`logs/history/`). When you log in the next day, it reads those files back so you don't lose your chat history.
2. **File Sharing**: When a teacher sends an assignment file (like a PDF), File I/O breaks that file down into raw data, sends it through the Socket, and the receiver's computer uses File I/O to put it back together and save it in the `downloads` folder!

---

## 🏗️ Summary
By combining **Java** (the brain), **Swing** (the face), **Sockets** (the telephone wires), **Multithreading** (doing many things at once), and **File I/O** (saving/loading data), we created a fully functional, real-time classroom chat application that works without needing the internet!
