const mongoose = require('mongoose');

const chatSessionSchema = new mongoose.Schema({
    userId: {
        type: mongoose.Schema.Types.ObjectId,
        ref: 'User',
        required: true
    },
    title: {
        type: String,
        default: 'Cuộc trò chuyện mới'
    },
    chatType: {
        type: String,
        enum: ['GIAI_THICH', 'TAO_QUIZ', 'LO_TRINH', 'TRO_CHUYEN', 'AI_ASSISTANT'],
        default: 'TRO_CHUYEN'
    },
    isPinned: {
        type: Boolean,
        default: false
    },
    folder: {
        type: String,
        default: 'Chung',
        trim: true
    }
}, {
    timestamps: true
});

module.exports = mongoose.model('ChatSession', chatSessionSchema);
