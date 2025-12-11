// Convert hand rank number to readable name
export function getRankName(rankValue: number): string {
  switch (rankValue) {
    case 7:
      return "Five of a Kind";
    case 6:
      return "Four of a Kind";
    case 5:
      return "Full House";
    case 4:
      return "Straight";
    case 3:
      return "Three of a Kind";
    case 2:
      return "Two Pair";
    case 1:
      return "One Pair";
    case 0:
      return "Bust";
    default:
      return "";
  }
}
