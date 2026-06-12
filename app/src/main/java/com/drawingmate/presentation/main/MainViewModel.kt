package com.drawingmate.presentation.main

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drawingmate.domain.model.Couple
import com.drawingmate.domain.model.Drawing
import com.drawingmate.domain.model.User

import com.drawingmate.domain.usecase.ObserveDrawingsUseCase
import com.drawingmate.domain.usecase.SendPingUseCase
import com.drawingmate.domain.usecase.UpdateDrawingGuessStatusUseCase
import com.drawingmate.domain.usecase.AddFailedGuessUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlin.math.absoluteValue

data class MainUiState(
    val myMissionDrawing: Drawing? = null,
    val partnerMissionDrawing: Drawing? = null,
    val quizDrawings: List<Drawing> = emptyList(),
    val dailyMission: String = "",
    val lastPingReceived: String? = null,
    val lastPingTime: Long? = null,
    val isSendingPing: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val observeDrawingsUseCase: ObserveDrawingsUseCase,
    private val sendPingUseCase: SendPingUseCase,
    private val updateDrawingGuessStatusUseCase: UpdateDrawingGuessStatusUseCase,
    private val addFailedGuessUseCase: AddFailedGuessUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var isFirstObserve = true
    private var lastShownPingTime: Long = 0L

    private val missions = listOf(
        "내가 좋아하는 자동차",
        "내 방 책상 위",
        "우리가 자주 쓰는 머그컵",
        "스마트폰 케이스",
        "키우고 싶은 반려동물",
        "아침에 눈 떴을 때 보이는 것",
        "가장 아끼는 신발",
        "창밖 풍경",
        "비 오는 날의 우산",
        "내 지갑 속",
        "우리가 함께 맞춘 커플템",
        "푹신한 베개와 이불",
        "칫솔과 치약",
        "좋아하는 식물 (화분)",
        "손목시계",
        "예쁜 무드등",
        "내가 쓰는 안경이나 선글라스",
        "우리 집 냉장고 안",
        "자주 메는 가방",
        "귀여운 열쇠고리",
        "텔레비전과 리모컨",
        "거울에 비친 내 모습",
        "포근한 스웨터",
        "세탁기 돌아가는 모습",
        "좋아하는 향수병",
        "노트북과 마우스",
        "자전거",
        "샤워기에서 떨어지는 물방울",
        "탁상 달력",
        "예쁜 다이어리와 펜",
        "공원 벤치",
        "따뜻한 빛의 가로등",
        "빨간 우체통",
        "예쁜 디자인의 벽시계",
        "리본이 달린 선물 상자",
        "내가 주로 타는 버스나 지하철",
        "이어폰/헤드폰",
        "카메라",
        "머리빗",
        "챙이 넓은 모자",
        "오늘 당장 먹고 싶은 야식",
        "우리가 처음 같이 먹은 음식",
        "달콤하고 알록달록한 마카롱",
        "보글보글 찌개",
        "시원한 아이스크림",
        "과일 듬뿍 생크림 케이크",
        "떡볶이와 튀김",
        "따뜻한 아메리카노 한 잔",
        "삼겹살 굽는 모습",
        "초밥 세트",
        "햄버거와 감자튀김",
        "내가 제일 좋아하는 과일",
        "붕어빵 (팥 vs 슈크림)",
        "메이플 시럽을 뿌린 와플",
        "팝콘과 콜라",
        "양은 냄비에 끓인 라면",
        "여유로운 주말의 브런치",
        "시원하고 달콤한 수박 화채",
        "몽글몽글 솜사탕",
        "하트 모양 달고나",
        "바삭하고 달콤한 츄러스",
        "신선한 샌드위치",
        "길거리 핫도그",
        "반짝이는 탕후루",
        "시원한 팥빙수",
        "초코칩 쿠키와 우유",
        "건강한 샐러드",
        "짜장면과 탕수육",
        "타코야끼",
        "상큼한 알록달록 과일 에이드",
        "반숙 계란후라이",
        "바삭한 크루아상",
        "모락모락 김이 나는 찐만두",
        "바삭한 돈까스",
        "돌돌 말아먹는 파스타",
        "속이 꽉 찬 김밥",
        "알록달록 도넛",
        "호호 불어먹는 군고구마",
        "탱글탱글한 푸딩",
        "귀여운 컵케이크",
        "우리가 처음 만난 장소",
        "꼭 가보고 싶은 해외 휴양지",
        "에펠탑 앞에서의 데이트",
        "밤하늘의 별이 쏟아지는 캠핑장",
        "제주도 푸른 바다",
        "놀이공원 대관람차",
        "조용한 숲속 오두막",
        "눈 내리는 스키장",
        "신비로운 수족관 (아쿠아리움)",
        "꽃이 만발한 온실 식물원",
        "야경이 멋진 루프탑 카페",
        "기차역 승강장",
        "한적한 시골 마을",
        "여름날의 워터파크",
        "조용한 미술관 또는 박물관",
        "모래성이 있는 해수욕장",
        "벚꽃이 흩날리는 공원",
        "사막과 오아시스",
        "우주 정거장",
        "심해 속 용궁",
        "따뜻한 야외 온천",
        "반짝이는 조명이 가득한 도시",
        "밤바다를 비추는 등대",
        "신비로운 동굴 탐험",
        "산 정상에서 바라본 일출",
        "비행기 창문 밖으로 본 구름",
        "초호화 크루즈 여행",
        "고즈넉한 한옥마을",
        "책이 가득한 도서관",
        "볼링장 데이트",
        "영화관 커플석",
        "만화방에서 뒹굴거리는 모습",
        "한강 공원 돗자리 위",
        "호캉스 수영장",
        "호박마차가 있는 동화 속 성",
        "야구장 직관 데이트",
        "귀여운 고양이 카페",
        "활기찬 야시장 구경",
        "낭만적인 카라반 캠핑",
        "스쿠버다이빙 하는 바닷속",
        "로또 1등에 당첨된 우리의 모습",
        "10년 뒤 우리의 모습",
        "무인도에 단둘이 떨어졌을 때 우리의 집 짓기",
        "초능력이 생긴다면? (비행, 투명인간 등)",
        "하늘을 나는 양탄자를 탄 우리",
        "서로의 옷을 바꿔 입은 모습",
        "내가 동물이 된다면 어떤 동물일까?",
        "타임머신을 타고 조선시대로 간 우리",
        "귀여운 외계인을 만났을 때",
        "마법사가 되어 요술봉을 흔드는 모습",
        "성별이 바뀐다면?",
        "우리가 아이돌 그룹으로 데뷔한다면",
        "요리사가 되어 서로에게 요리해주는 상황",
        "비 오는 날 우산이 하나밖에 없을 때",
        "거대한 케이크 마을에 놀러 간 상황",
        "화가 난 너를 귀엽게 달래주는 나의 방법",
        "서프라이즈 이벤트를 준비하는 모습",
        "우아하게 왈츠를 추는 우리",
        "깜짝 놀래키기 장난을 치는 모습",
        "보드게임에서 내가 졌을 때의 딱밤 맞기",
        "우리가 영화 속 주인공이라면 (동화 속 왕자와 공주)",
        "산타클로스와 루돌프가 된 우리의 모습",
        "같이 셀카를 찍는데 한 명이 브이(V) 장난치는 상황",
        "둘이서 밴드를 결성해 기타 치는 모습",
        "무거운 짐을 거뜬히 들어주는 듬직한 모습",
        "머리를 맞대고 같이 퍼즐을 맞추는 모습",
        "색종이로 함께 만든 귀여운 동물 농장",
        "같이 운동장 트랙을 나란히 달리는 모습",
        "처음 손 잡았을 때의 설렘",
        "서로 얼굴 그려주기 (초상화 그리는 모습)",
        "내가 만약 말하는 로봇이라면",
        "우리가 비디오 게임 세계 속에 들어갔다면",
        "함께 듀엣곡을 부르며 마주 보는 모습",
        "놀이공원 롤러코스터 맨 앞자리에 탄 우리",
        "보물 지도를 들고 탐험하는 모험가",
        "하얀 눈밭에서 눈사람을 만드는 모습",
        "다리 아플 때 서로를 업어주는 상황",
        "서로의 머리를 예쁘게 빗어주는 모습",
        "레드카펫 위를 걷는 유명 스타 커플",
        "우리가 엄지손가락만 한 작은 요정이라면",
        "'사랑'하면 떠오르는 모양",
        "우리의 현재 기분을 색깔로 표현한다면",
        "서로의 가장 예쁜/멋진 신체 부위",
        "내가 너에게 반했던 첫 순간",
        "화해할 때 주는 선물이나 행동",
        "내 머릿속의 뇌 구조 (너의 지분은?)",
        "너를 부르는 애칭을 그림으로 표현하기",
        "우리의 탄생화 또는 탄생석",
        "너를 볼 때 나의 심장 박동",
        "'행복'을 그릇에 담는다면",
        "우리의 성격(MBTI 등)을 동물로 비유하기",
        "나를 웃게 만드는 너의 표정",
        "귀엽게 질투하는 나의 모습",
        "떨어져 있을 때 너를 생각하는 나",
        "우리가 운명처럼 연결되어 있다는 느낌 (빨간 실 등)",
        "서로에게 주고 싶은 세상에 하나뿐인 꽃다발",
        "서로의 손을 꼭 잡은 모습",
        "'설렘'을 표현하는 그림",
        "따뜻하고 포근한 포옹",
        "손깍지",
        "이마에 가볍게 뽀뽀",
        "우리 관계를 튼튼한 나무에 비유한다면",
        "나의 수호천사가 된 너",
        "'평화로운 일상'의 한 장면",
        "우울할 때 등을 토닥여주는 손길",
        "너에게 불러주고 싶은 자장가 (이미지화)",
        "우리의 온도차 (열이 많은 사람 vs 추위 타는 사람)",
        "내가 생각하는 너의 귀여운 매력 포인트",
        "백발의 할아버지 할머니가 되어서도 손잡고 걷는 모습",
        "우리의 다짐/약속을 담은 징표 (반지 등)",
        "너를 향한 내 마음의 크기를 과일에 비유한다면",
        "첫 데이트 날의 공기와 분위기",
        "'위로'가 필요할 때 꽉 안아주는 모습",
        "이불 덮고 비밀 이야기 속닥속닥",
        "서로가 생각하는 나의 첫인상",
        "내가 닮고 싶은 너의 좋은 습관",
        "우리가 공유하는 긍정적인 목표",
        "내 마음의 열쇠를 가진 너",
        "'우주만큼 사랑해'를 그림으로 표현하기",
        "오늘 하루 수고한 너에게 씌워주는 왕관"
    )

    init {
        val formatter = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
        formatter.timeZone = java.util.TimeZone.getTimeZone("Asia/Seoul")
        val today = formatter.format(Date())
        val index = today.hashCode().absoluteValue % missions.size
        _uiState.value = _uiState.value.copy(dailyMission = missions[index])
    }

    fun observeDrawingsAndPings(user: User, couple: Couple) {
        val formatter = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
        formatter.timeZone = java.util.TimeZone.getTimeZone("Asia/Seoul")
        val today = formatter.format(Date())
        val partnerId = if (couple.user1Id == user.uid) couple.user2Id else couple.user1Id
        Log.d("MainViewModel", "observeDrawingsAndPings: user.uid=${user.uid}, partnerId=$partnerId, today=$today, couple.id=${couple.id}")

        viewModelScope.launch {
            val pingTime = couple.lastPingTime ?: 0L
            val isNewPing = pingTime != lastShownPingTime
            val isFromPartner = couple.lastPingSentBy == partnerId
            val hasPing = couple.lastPingType != null

            if (isFirstObserve) {
                isFirstObserve = false
                lastShownPingTime = pingTime
                val isRecent = (System.currentTimeMillis() - pingTime) < 10_000
                if (isFromPartner && hasPing && isRecent) {
                    showPing(couple.lastPingType!!, pingTime)
                }
            } else {
                if (isFromPartner && hasPing && isNewPing) {
                    lastShownPingTime = pingTime
                    showPing(couple.lastPingType!!, pingTime)
                }
            }
        }

        viewModelScope.launch {
            observeDrawingsUseCase(couple.id, today).collectLatest { drawings ->
                val missionDrawings = drawings.filter { !it.isQuiz }
                val quizDrawings = drawings.filter { it.isQuiz }.sortedByDescending { it.createdAt }.take(10)

                val myDraw = missionDrawings.find { it.userId == user.uid }
                val partnerDraw = missionDrawings.find { it.userId == partnerId }
                
                Log.d("MainViewModel", "Drawings update: myMission=${myDraw != null}, partnerMission=${partnerDraw != null}, quizzes=${quizDrawings.size}")
                
                _uiState.value = _uiState.value.copy(
                    myMissionDrawing = myDraw,
                    partnerMissionDrawing = partnerDraw,
                    quizDrawings = quizDrawings
                )
            }
        }
    }

    fun sendEmotionPing(coupleId: String, senderId: String, pingType: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSendingPing = true)
            sendPingUseCase(coupleId, senderId, pingType)
                .onFailure {
                    _uiState.value = _uiState.value.copy(error = it.localizedMessage ?: "핑 보내기 실패")
                }
            _uiState.value = _uiState.value.copy(isSendingPing = false)
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun markAsGuessed(drawingId: String) {
        viewModelScope.launch {
            updateDrawingGuessStatusUseCase(drawingId, true)
                .onFailure {
                    _uiState.value = _uiState.value.copy(error = it.localizedMessage ?: "정답 상태 업데이트 실패")
                }
        }
    }

    fun addFailedGuess(drawingId: String, guess: String) {
        viewModelScope.launch {
            addFailedGuessUseCase(drawingId, guess)
        }
    }

    private fun showPing(pingType: String, pingTime: Long) {
        _uiState.value = _uiState.value.copy(
            lastPingReceived = pingType,
            lastPingTime = pingTime
        )
        viewModelScope.launch {
            kotlinx.coroutines.delay(4000)
            if (_uiState.value.lastPingTime == pingTime) {
                _uiState.value = _uiState.value.copy(
                    lastPingReceived = null,
                    lastPingTime = null
                )
            }
        }
    }
}
