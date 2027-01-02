package com.xiaomicalendar.lock.data

import kotlin.random.Random

data class MotivationalQuote(
    val text: String,
    val author: String
)

object MotivationalQuotes {

    val all: List<MotivationalQuote> = listOf(
        // Vietnamese curated quotes (65)
        MotivationalQuote(
            text = "Đường đi khó không khó vì ngăn sông cách núi, mà khó vì lòng người ngại núi e sông.",
            author = "Nguyễn Bá Học"
        ),
        MotivationalQuote(
            text = "Không có việc gì khó, chỉ sợ lòng không bền.",
            author = "Hồ Chí Minh"
        ),
        MotivationalQuote(
            text = "Đời phải trải qua giông tố nhưng không được cúi đầu trước giông tố.",
            author = "Đặng Thùy Trâm"
        ),
        MotivationalQuote(
            text = "Hiền tài là nguyên khí của quốc gia.",
            author = "Thân Nhân Trung"
        ),
        MotivationalQuote(
            text = "Thiện căn ở tại lòng ta, chữ tâm kia mới bằng ba chữ tài.",
            author = "Nguyễn Du"
        ),
        MotivationalQuote(
            text = "Sống là cho, đâu chỉ nhận riêng mình.",
            author = "Tố Hữu"
        ),
        MotivationalQuote(
            text = "Sống trong đời sống cần có một tấm lòng.",
            author = "Trịnh Công Sơn"
        ),
        MotivationalQuote(
            text = "Mỗi ngày tôi chọn một niềm vui, chọn những bông hoa và những nụ cười.",
            author = "Trịnh Công Sơn"
        ),
        MotivationalQuote(
            text = "Mỉm cười, hít thở và đi thật chậm.",
            author = "Thích Nhất Hạnh"
        ),
        MotivationalQuote(
            text = "Không có bùn thì làm sao có hoa sen.",
            author = "Thích Nhất Hạnh"
        ),
        MotivationalQuote(
            text = "Hạnh phúc không phải là đích đến, mà là con đường ta đang đi.",
            author = "Thích Nhất Hạnh"
        ),
        MotivationalQuote(
            text = "Có công mài sắt, có ngày nên kim.",
            author = "Tục ngữ Việt Nam"
        ),
        MotivationalQuote(
            text = "Thất bại là mẹ thành công.",
            author = "Tục ngữ Việt Nam"
        ),
        MotivationalQuote(
            text = "Lửa thử vàng, gian nan thử sức.",
            author = "Tục ngữ Việt Nam"
        ),
        MotivationalQuote(
            text = "Chớ thấy sóng cả mà ngã tay chèo.",
            author = "Tục ngữ Việt Nam"
        ),
        MotivationalQuote(
            text = "Đi một ngày đàng, học một sàng khôn.",
            author = "Tục ngữ Việt Nam"
        ),
        MotivationalQuote(
            text = "Kiến tha lâu cũng đầy tổ.",
            author = "Tục ngữ Việt Nam"
        ),
        MotivationalQuote(
            text = "Một cây làm chẳng nên non, ba cây chụm lại nên hòn núi cao.",
            author = "Ca dao Việt Nam"
        ),
        MotivationalQuote(
            text = "Chớ than phận khó ai ơi, còn da lông mọc, còn chồi nảy cây.",
            author = "Ca dao Việt Nam"
        ),
        MotivationalQuote(
            text = "Học, học nữa, học mãi.",
            author = "V.I. Lenin"
        ),
        MotivationalQuote(
            text = "Hành trình vạn dặm bắt đầu từ một bước chân.",
            author = "Lão Tử"
        ),
        MotivationalQuote(
            text = "Biết người là trí, biết mình mới là sáng.",
            author = "Lão Tử"
        ),
        MotivationalQuote(
            text = "Thắng người là có sức, thắng mình mới thật sự mạnh.",
            author = "Lão Tử"
        ),
        MotivationalQuote(
            text = "Không quan trọng bạn đi chậm thế nào, miễn là bạn không dừng lại.",
            author = "Khổng Tử"
        ),
        MotivationalQuote(
            text = "Học mà không suy nghĩ thì vô ích, suy nghĩ mà không học thì nguy hiểm.",
            author = "Khổng Tử"
        ),
        MotivationalQuote(
            text = "Trên đời vốn làm gì có đường, người ta đi mãi thì thành đường thôi.",
            author = "Lỗ Tấn"
        ),
        MotivationalQuote(
            text = "Ngã bảy lần, đứng dậy tám lần.",
            author = "Ngạn ngữ Nhật Bản"
        ),
        MotivationalQuote(
            text = "Muốn đi nhanh hãy đi một mình, muốn đi xa hãy đi cùng nhau.",
            author = "Ngạn ngữ châu Phi"
        ),
        MotivationalQuote(
            text = "Thời điểm tốt nhất để trồng cây là 20 năm trước. Thời điểm tốt thứ hai là hôm nay.",
            author = "Ngạn ngữ Trung Hoa"
        ),
        MotivationalQuote(
            text = "Đừng sợ đi chậm, chỉ sợ đứng yên.",
            author = "Ngạn ngữ Trung Hoa"
        ),
        MotivationalQuote(
            text = "Nước nhỏ giọt lâu ngày xuyên thủng đá không phải nhờ sức mạnh, mà nhờ bền bỉ.",
            author = "Ovid"
        ),
        MotivationalQuote(
            text = "Không phải vì khó mà ta không dám, chính vì ta không dám nên mới thành khó.",
            author = "Seneca"
        ),
        MotivationalQuote(
            text = "Ta thường đau khổ trong tưởng tượng nhiều hơn là trong thực tế.",
            author = "Seneca"
        ),
        MotivationalQuote(
            text = "Lãng phí cuộc đời là khi ta cứ mãi trì hoãn việc sống.",
            author = "Seneca"
        ),
        MotivationalQuote(
            text = "Hạnh phúc của cuộc đời bạn phụ thuộc vào chất lượng suy nghĩ của bạn.",
            author = "Marcus Aurelius"
        ),
        MotivationalQuote(
            text = "Chướng ngại trên đường đi sẽ trở thành chính con đường.",
            author = "Marcus Aurelius"
        ),
        MotivationalQuote(
            text = "Bạn có quyền năng với tâm trí mình, chứ không phải với sự việc bên ngoài.",
            author = "Marcus Aurelius"
        ),
        MotivationalQuote(
            text = "Chúng ta là những gì ta lặp đi lặp lại. Vì vậy, sự xuất sắc là một thói quen.",
            author = "Will Durant"
        ),
        MotivationalQuote(
            text = "Cội rễ của học vấn thì đắng cay, nhưng hoa trái lại vô cùng ngọt ngào.",
            author = "Aristotle"
        ),
        MotivationalQuote(
            text = "Đừng cố trở thành người thành công, hãy cố trở thành người có giá trị.",
            author = "Albert Einstein"
        ),
        MotivationalQuote(
            text = "Giữa lòng khó khăn luôn ẩn chứa cơ hội.",
            author = "Albert Einstein"
        ),
        MotivationalQuote(
            text = "Trí tưởng tượng quan trọng hơn kiến thức.",
            author = "Albert Einstein"
        ),
        MotivationalQuote(
            text = "Cuộc sống giống như đi xe đạp: để giữ thăng bằng, bạn phải tiếp tục tiến về phía trước.",
            author = "Albert Einstein"
        ),
        MotivationalQuote(
            text = "Thiên tài là 1% cảm hứng và 99% mồ hôi.",
            author = "Thomas Edison"
        ),
        MotivationalQuote(
            text = "Tôi không thất bại. Tôi chỉ vừa tìm ra 10.000 cách không hiệu quả.",
            author = "Thomas Edison"
        ),
        MotivationalQuote(
            text = "Mọi việc đều có vẻ bất khả thi cho đến khi nó được hoàn thành.",
            author = "Nelson Mandela"
        ),
        MotivationalQuote(
            text = "Giáo dục là vũ khí mạnh nhất mà bạn có thể dùng để thay đổi thế giới.",
            author = "Nelson Mandela"
        ),
        MotivationalQuote(
            text = "Tôi không sợ người luyện 10.000 cú đá một lần, chỉ sợ người luyện một cú đá 10.000 lần.",
            author = "Lý Tiểu Long"
        ),
        MotivationalQuote(
            text = "Hãy như nước, bạn của tôi.",
            author = "Lý Tiểu Long"
        ),
        MotivationalQuote(
            text = "Khi bạn thực sự khao khát điều gì, cả vũ trụ sẽ hợp lực giúp bạn đạt được.",
            author = "Paulo Coelho"
        ),
        MotivationalQuote(
            text = "Điều cốt yếu thì vô hình trước mắt thường, người ta chỉ thấy rõ bằng trái tim.",
            author = "Antoine de Saint-Exupéry"
        ),
        MotivationalQuote(
            text = "Nếu bạn có thể mơ ước về nó, bạn có thể làm được nó.",
            author = "Walt Disney"
        ),
        MotivationalQuote(
            text = "Cách để bắt đầu là ngừng nói và bắt tay vào làm.",
            author = "Walt Disney"
        ),
        MotivationalQuote(
            text = "Bí quyết tiến về phía trước là hãy bắt đầu ngay.",
            author = "Mark Twain"
        ),
        MotivationalQuote(
            text = "Lòng can đảm là chế ngự nỗi sợ, chứ không phải không biết sợ.",
            author = "Mark Twain"
        ),
        MotivationalQuote(
            text = "Hãy là sự thay đổi mà bạn muốn nhìn thấy trên thế giới này.",
            author = "Mahatma Gandhi"
        ),
        MotivationalQuote(
            text = "Sống như thể ngày mai bạn sẽ chết. Học như thể bạn sẽ sống mãi mãi.",
            author = "Mahatma Gandhi"
        ),
        MotivationalQuote(
            text = "Điều gì không quật ngã được tôi sẽ làm tôi mạnh mẽ hơn.",
            author = "Friedrich Nietzsche"
        ),
        MotivationalQuote(
            text = "Người có lý do để sống có thể chịu đựng hầu như mọi nghịch cảnh.",
            author = "Friedrich Nietzsche"
        ),
        MotivationalQuote(
            text = "Đau đớn là điều không thể tránh khỏi, nhưng đau khổ là một sự lựa chọn.",
            author = "Haruki Murakami"
        ),
        MotivationalQuote(
            text = "Ngay cả đêm tối nhất rồi cũng sẽ kết thúc và mặt trời sẽ lại mọc.",
            author = "Victor Hugo"
        ),
        MotivationalQuote(
            text = "Vết thương là nơi ánh sáng chiếu vào trong bạn.",
            author = "Rumi"
        ),
        MotivationalQuote(
            text = "Bạn không thể điều khiển hướng gió, nhưng bạn có thể điều chỉnh cánh buồm.",
            author = "Jimmy Dean"
        ),
        MotivationalQuote(
            text = "Tương lai thuộc về những ai tin vào vẻ đẹp của giấc mơ mình.",
            author = "Eleanor Roosevelt"
        ),
        MotivationalQuote(
            text = "Đầu tư vào tri thức luôn mang lại lợi nhuận cao nhất.",
            author = "Benjamin Franklin"
        ),

        // Classic English quotes (25)
        MotivationalQuote(
            text = "Stay hungry, stay foolish.",
            author = "Steve Jobs"
        ),
        MotivationalQuote(
            text = "The only way to do great work is to love what you do.",
            author = "Steve Jobs"
        ),
        MotivationalQuote(
            text = "Simplicity is the ultimate sophistication.",
            author = "Leonardo da Vinci"
        ),
        MotivationalQuote(
            text = "Whether you think you can, or you think you can't—you're right.",
            author = "Henry Ford"
        ),
        MotivationalQuote(
            text = "Action is the foundational key to all success.",
            author = "Pablo Picasso"
        ),
        MotivationalQuote(
            text = "Done is better than perfect.",
            author = "Sheryl Sandberg"
        ),
        MotivationalQuote(
            text = "Do what you can, with what you have, where you are.",
            author = "Theodore Roosevelt"
        ),
        MotivationalQuote(
            text = "Believe you can and you're halfway there.",
            author = "Theodore Roosevelt"
        ),
        MotivationalQuote(
            text = "The best way to predict the future is to invent it.",
            author = "Alan Kay"
        ),
        MotivationalQuote(
            text = "Nothing will work unless you do.",
            author = "Maya Angelou"
        ),
        MotivationalQuote(
            text = "Dream big and dare to fail.",
            author = "Norman Vaughan"
        ),
        MotivationalQuote(
            text = "Well begun is half done.",
            author = "Aristotle"
        ),
        MotivationalQuote(
            text = "Discipline equals freedom.",
            author = "Jocko Willink"
        ),
        MotivationalQuote(
            text = "Small daily improvements over time lead to stunning results.",
            author = "Robin Sharma"
        ),
        MotivationalQuote(
            text = "You miss 100% of the shots you don't take.",
            author = "Wayne Gretzky"
        ),
        MotivationalQuote(
            text = "Turn your wounds into wisdom.",
            author = "Oprah Winfrey"
        ),
        MotivationalQuote(
            text = "Everything you've ever wanted is sitting on the other side of fear.",
            author = "George Addair"
        ),
        MotivationalQuote(
            text = "The only limit to our realization of tomorrow is our doubts of today.",
            author = "Franklin D. Roosevelt"
        ),
        MotivationalQuote(
            text = "Focus on being productive instead of busy.",
            author = "Tim Ferriss"
        ),
        MotivationalQuote(
            text = "What we think, we become.",
            author = "Buddha"
        ),
        MotivationalQuote(
            text = "Keep your face always toward the sunshine—and shadows will fall behind you.",
            author = "Walt Whitman"
        ),
        MotivationalQuote(
            text = "Courage is grace under pressure.",
            author = "Ernest Hemingway"
        ),
        MotivationalQuote(
            text = "Fortune favors the bold.",
            author = "Virgil"
        ),
        MotivationalQuote(
            text = "Make each day your masterpiece.",
            author = "John Wooden"
        ),
        MotivationalQuote(
            text = "The harder I work, the luckier I get.",
            author = "Gary Player"
        )
    )

    fun randomQuote(
        excludeIndex: Int = -1,
        random: Random = Random.Default
    ): Pair<Int, MotivationalQuote> {
        val count = all.size
        val index = if (excludeIndex in all.indices && count > 1) {
            val pick = random.nextInt(count - 1)
            if (pick >= excludeIndex) pick + 1 else pick
        } else {
            random.nextInt(count)
        }
        return index to all[index]
    }
}
