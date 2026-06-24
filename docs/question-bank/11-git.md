# Git 使用

1. Git 的暂存区（staging area）是什么？git add 有什么用？为什么要先 add 再 commit？

    **答案：** 暂存区是工作目录和本地仓库之间的中间区域。git add 将文件变更放入暂存区，git commit 将暂存区内容提交到仓库。先 add 再 commit 可以精细控制每次提交包含哪些文件——改了两个文件但只想提交其中一个时，只 add 那个文件即可。

2. git commit 的常用用法有哪些？-m 参数和 -am 参数分别有什么用？

    **答案：** git commit -m "消息" 提交已暂存（staged）的变更。git commit -am "消息" 跳过 git add，直接提交所有已跟踪文件的变更（不适用于新增文件）。git commit --amend 修改最近一次提交的消息或内容。

3. git pull 和 git fetch 有什么区别？

    **答案：** git fetch 只从远程下载最新数据到本地仓库，不自动合并。git pull = git fetch + git merge，下载并自动合并到当前分支。

4. git push 做什么？第一次推送新分支到远程需要加什么参数？

    **答案：** git push 将本地提交推送到远程仓库。第一次推送新分支需要加 -u 参数建立追踪关系：git push -u origin <branch-name>，后续可直接 git push。

5. git rebase 怎么用？和 git merge 的区别是什么？

    **答案：** git rebase main 将当前分支的提交"移植"到 main 分支顶部，历史线更线性。merge 创建合并提交保留分支分叉。rebase 适合个人分支整理历史，merge 适合公共分支保留合并记录。注意：不要对已推送的公共分支 rebase。

6. git merge 时遇到冲突怎么处理？

    **答案：** Git 会在冲突文件中标记 <<<<<<< 和 >>>>>>> 区域。手动编辑解决冲突后，git add 标记为已解决，然后 git commit 完成合并。
