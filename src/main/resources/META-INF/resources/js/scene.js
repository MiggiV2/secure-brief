export function chooseScene({ reducedMotion, saveData, phone, tablet }) {
  if (reducedMotion || saveData) {
    return null;
  }
  if (phone) {
    return 'phone';
  }
  return tablet ? null : 'desk';
}
