"""Apply a minimal, repeatable patch to a COPY of the saved FloppyBox TAB config."""
from pathlib import Path
import sys,yaml
src,dest=map(Path,sys.argv[1:3])
if src.resolve()==dest.resolve():raise ValueError("Choose a separate output file")
before=src.read_bytes().decode("utf-8")
nl="\r\n" if "\r\n" in before else "\n"
expected=yaml.safe_load(before)
placeholder="%floppybox_gems%"
refresh=expected["placeholder-refresh-intervals"]
boards=expected["scoreboard"]["scoreboards"]
out=before
for key in ("floppy","floppyClassic","floppy3d"):
    board=boards[key]["lines"]
    sep="  &8»  " if key=="floppyClassic" else "||"
    gem=" &f" if key=="floppy3d" else " &#51F7DB◆"
    new=gem+" &#E9E1FFGems"+sep+"&#51F7DB"+placeholder+" "
    if key=="floppy3d":
        for icon in ["",""]:assert any(icon in line for line in board)
        # Reuse the server's faceted purple gem on the wallet line.
        old=" &f &f&l%player%"
        if old in board:
            nick=" &#CD9CFF✦ &f&l%player%"
            board[board.index(old)]=nick
            out=out.replace("'"+old+"'","'"+nick+"'")
    current=[i for i,v in enumerate(board) if placeholder in v]
    if current:
        assert len(current)==1
        idx=current[0]
        if key=="floppy3d" and board[idx]!=new:
            start=out.index("    floppy3d:"+nl)
            out=out[:start]+out[start:].replace("'"+board[idx]+"'","'"+new+"'",1)
            board[idx]=new
    else:
        idx,=[i for i,v in enumerate(board) if "%statistic_hours_played%" in v]
        marker="        - '"+board[idx]+"'"+nl
        assert out.count(marker)==1
        out=out.replace(marker,marker+"        - '"+new+"'"+nl)
        board.insert(idx+1,new)
    assert len(board)<=15
if placeholder not in refresh:
    refresh[placeholder]=500
    out=out.replace("placeholder-refresh-intervals:"+nl,"placeholder-refresh-intervals:"+nl+'  "%floppybox_gems%": 500'+nl)
assert yaml.safe_load(out)==expected, "TAB layout changed. Review the small patch manually."
dest.parent.mkdir(parents=True,exist_ok=True)
dest.write_bytes(out.encode("utf-8"))
print("All three TAB boards verified. Unrelated settings retained.")
