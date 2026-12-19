// edit.js - Saare pages ke liye common Edit Mode
document.addEventListener("DOMContentLoaded", () => {
  // Header me jo plus (+) wala icon hai, usko dhundho
  // (Ye usually header ke andar sabse pehla <a> tag hota hai)
  const headerLinks = document.querySelectorAll("header .top a");
  let editBtn = null;

  // Agar usme 'channel.html' ka link hai, toh wahi hamara plus icon hai
  headerLinks.forEach(link => {
    if (link.href.includes("channel.html") || link.getAttribute("aria-label") === "Channel Viewer") {
      editBtn = link;
    }
  });

  if (editBtn) {
    // Link ko disable karo taaki page change na ho
    editBtn.href = "javascript:void(0);";
    editBtn.style.cursor = "pointer";
    
    // Click event lagao
    editBtn.addEventListener("click", (e) => {
      e.preventDefault();
      const isEditOn = document.designMode === "on";
      document.designMode = isEditOn ? "off" : "on";
      
      // Jab Edit ON ho toh icon ka color Red kar do
      if (document.designMode === "on") {
        editBtn.style.color = "#e62117"; 
      } else {
        editBtn.style.color = "inherit";
      }
    });
  }
});

<script>
(function () {
  function updateTime() {
    var el = document.getElementById('currentTime');
    if (!el) return;
    var d = new Date();
    el.textContent =
      String(d.getHours()).padStart(2, '0') + ':' +
      String(d.getMinutes()).padStart(2, '0');
  }
  updateTime();
  setInterval(updateTime, 1000);
})();
</script>