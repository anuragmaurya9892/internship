$(function() {
    // Form validation and student addition
    $("#studentForm").submit(function(e) {
        e.preventDefault();

        let name = $("#name").val().trim();
        let email = $("#email").val().trim();
        let pattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

        if (name === "" || !pattern.test(email)) {
            $("#message").css("color", "red")
                .text("Enter valid student details");
            return;
        }

        // Create elements safely using text()
        let item = $("<li>");
        $("<span>").text(name + " - " + email).appendTo(item);

        $("<button>", { type: "button" })
            .text("Delete")
            .addClass("delete")
            .appendTo(item);

        $("#studentList").append(item);

        $("#message").css("color", "green")
            .text("Student added successfully!");

        $("#studentForm")[0].reset();
        $("#name").focus();
    });

    // Event delegation handles dynamically added Delete buttons
    $("#studentList").on("click", ".delete", function() {
        $(this).closest("li").fadeOut(500, function() {
            $(this).remove();
        });
    });

    // Hide and show student records
    $("#toggle").click(function() {
        $("#studentList").slideToggle(500);
    });
});
